// Edge function: the sender's phone calls this to raise an alert.
// It stores the alert, finds opted-in helpers within 500 m, and pushes to them with Firebase.
// Secrets needed: FIREBASE_SERVICE_ACCOUNT (the service account JSON, as one string).
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const RADIUS_METERS = 500;
const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { ...cors, "Content-Type": "application/json" } });

function b64url(data: ArrayBuffer | string): string {
  const bytes = typeof data === "string" ? new TextEncoder().encode(data) : new Uint8Array(data);
  let s = "";
  bytes.forEach((b) => (s += String.fromCharCode(b)));
  return btoa(s).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

async function firebaseAccessToken(sa: { client_email: string; private_key: string }): Promise<string> {
  const now = Math.floor(Date.now() / 1000);
  const header = b64url(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const claim = b64url(JSON.stringify({
    iss: sa.client_email,
    scope: "https://www.googleapis.com/auth/firebase.messaging",
    aud: "https://oauth2.googleapis.com/token",
    iat: now,
    exp: now + 3600,
  }));
  const pem = sa.private_key.replace(/-----[^-]+-----/g, "").replace(/\s/g, "");
  const der = Uint8Array.from(atob(pem), (c) => c.charCodeAt(0));
  const key = await crypto.subtle.importKey(
    "pkcs8", der, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"],
  );
  const sig = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, new TextEncoder().encode(`${header}.${claim}`));
  const res = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion: `${header}.${claim}.${b64url(sig)}`,
    }),
  });
  const body = await res.json();
  if (!body.access_token) throw new Error("Firebase auth failed");
  return body.access_token;
}

function randomCode(length: number): string {
  const chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  const bytes = crypto.getRandomValues(new Uint8Array(length));
  return Array.from(bytes, (b) => chars[b % chars.length]).join("");
}

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return json({ error: "method not allowed" }, 405);

  const url = Deno.env.get("SUPABASE_URL")!;
  const authHeader = req.headers.get("Authorization") ?? "";

  const userClient = createClient(url, Deno.env.get("SUPABASE_ANON_KEY")!, {
    global: { headers: { Authorization: authHeader } },
  });
  const { data: { user } } = await userClient.auth.getUser();
  if (!user) return json({ error: "not signed in" }, 401);

  const { lat, lng } = await req.json().catch(() => ({}));
  if (typeof lat !== "number" || typeof lng !== "number" || Math.abs(lat) > 90 || Math.abs(lng) > 180) {
    return json({ error: "lat and lng are required" }, 400);
  }

  const admin = createClient(url, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!);

  const { data: alert, error } = await admin
    .from("alerts")
    .insert({ user_id: user.id, pseudonym: `Neighbour-${randomCode(4)}`, lat, lng })
    .select("id")
    .single();
  if (error || !alert) return json({ error: "could not create alert" }, 500);

  const { data: helpers } = await admin.rpc("nearby_helpers", {
    p_lat: lat, p_lng: lng, p_radius: RADIUS_METERS, p_except: user.id,
  });
  const list: { user_id: string; fcm_token: string }[] = helpers ?? [];

  if (list.length > 0) {
    await admin.from("alert_recipients").insert(list.map((h) => ({ alert_id: alert.id, user_id: h.user_id })));
  }
  await admin.from("alerts").update({ notified_count: list.length }).eq("id", alert.id);

  // Push. The visible text is set on the phone and is deliberately neutral.
  let reached = 0;
  const saJson = Deno.env.get("FIREBASE_SERVICE_ACCOUNT");
  if (saJson && list.length > 0) {
    try {
      const sa = JSON.parse(saJson);
      const token = await firebaseAccessToken(sa);
      const results = await Promise.all(list.map(async (h) => {
        const res = await fetch(`https://fcm.googleapis.com/v1/projects/${sa.project_id}/messages:send`, {
          method: "POST",
          headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
          body: JSON.stringify({
            message: {
              token: h.fcm_token,
              data: { type: "alert", alert_id: alert.id },
              android: { priority: "HIGH" },
            },
          }),
        });
        return res.ok;
      }));
      reached = results.filter(Boolean).length;
    } catch (e) {
      console.error("push failed", e);
    }
  }

  return json({ id: alert.id, phones_notified: list.length, phones_reached: reached }, 201);
});
