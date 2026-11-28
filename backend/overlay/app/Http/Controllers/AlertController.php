<?php

namespace App\Http\Controllers;

use App\Models\Alert;
use App\Models\AlertResponse;
use App\Models\User;
use App\Services\PushService;
use Illuminate\Http\Request;
use Illuminate\Support\Str;

class AlertController extends Controller
{
    private const RADIUS_METERS = 500;
    private const FRESH_MINUTES = 15;

    /** Send an alert: store it and push it to opted-in helpers nearby. */
    public function store(Request $request, PushService $push)
    {
        $data = $request->validate([
            'lat' => 'required|numeric|between:-90,90',
            'lng' => 'required|numeric|between:-180,180',
        ]);

        $alert = Alert::create([
            'user_id' => $request->user()->id,
            'pseudonym' => 'Neighbour-' . Str::upper(Str::random(4)),
            'lat' => $data['lat'],
            'lng' => $data['lng'],
        ]);

        $helpers = $this->nearbyHelpers($data['lat'], $data['lng'], $request->user()->id);
        $reached = 0;
        foreach ($helpers as $helper) {
            if ($helper->fcm_token && $push->send($helper->fcm_token, [
                'type' => 'alert',
                'alert_id' => $alert->id,
            ])) {
                $reached++;
            }
        }
        $alert->update(['notified_count' => $helpers->count()]);

        return response()->json($this->summary($alert->fresh(), $reached), 201);
    }

    /** Status for the Sent screen: phones reached and who is on the way. */
    public function show(Request $request, Alert $alert)
    {
        abort_unless($alert->user_id === $request->user()->id, 403);

        return response()->json($this->summary($alert));
    }

    /** What a helper sees. Shows the pseudonym and position only while the alert is active. */
    public function helperView(Request $request, Alert $alert)
    {
        abort_unless($request->user()->helper_opt_in, 403);
        abort_unless($alert->status === 'active', 410);

        return response()->json([
            'id' => $alert->id,
            'pseudonym' => $alert->pseudonym,
            'lat' => (float) $alert->lat,
            'lng' => (float) $alert->lng,
        ]);
    }

    public function respond(Request $request, Alert $alert)
    {
        abort_unless($request->user()->helper_opt_in, 403);
        abort_unless($alert->status === 'active', 410);

        $data = $request->validate(['status' => 'required|in:coming,cannot']);

        AlertResponse::updateOrCreate(
            ['alert_id' => $alert->id, 'user_id' => $request->user()->id],
            ['status' => $data['status']]
        );

        return response()->json($this->summary($alert->fresh()));
    }

    /** "I'm safe, end alert". Only the sender can end her own alert. */
    public function end(Request $request, Alert $alert)
    {
        abort_unless($alert->user_id === $request->user()->id, 403);

        $alert->update(['status' => 'ended', 'ended_at' => now()]);

        return response()->json($this->summary($alert->fresh()));
    }

    private function summary(Alert $alert, ?int $reached = null): array
    {
        return [
            'id' => $alert->id,
            'status' => $alert->status,
            'phones_notified' => $alert->notified_count,
            'phones_reached' => $reached,
            'on_the_way' => $alert->responses()->where('status', 'coming')->count(),
        ];
    }

    private function nearbyHelpers(float $lat, float $lng, int $exceptUserId)
    {
        return User::query()
            ->where('helper_opt_in', true)
            ->where('id', '!=', $exceptUserId)
            ->whereNotNull('last_lat')
            ->where('last_seen_at', '>=', now()->subMinutes(self::FRESH_MINUTES))
            ->get()
            ->filter(fn (User $u) => $this->distanceMeters($lat, $lng, (float) $u->last_lat, (float) $u->last_lng) <= self::RADIUS_METERS)
            ->values();
    }

    private function distanceMeters(float $lat1, float $lng1, float $lat2, float $lng2): float
    {
        $r = 6371000;
        $dLat = deg2rad($lat2 - $lat1);
        $dLng = deg2rad($lng2 - $lng1);
        $a = sin($dLat / 2) ** 2 + cos(deg2rad($lat1)) * cos(deg2rad($lat2)) * sin($dLng / 2) ** 2;

        return 2 * $r * asin(min(1, sqrt($a)));
    }
}
