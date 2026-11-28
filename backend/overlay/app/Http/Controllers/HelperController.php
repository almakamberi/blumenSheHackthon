<?php

namespace App\Http\Controllers;

use Illuminate\Http\Request;

class HelperController extends Controller
{
    /** Opt in or out of being a helper. The user can leave at any time. */
    public function optIn(Request $request)
    {
        $data = $request->validate(['opt_in' => 'required|boolean']);
        $request->user()->forceFill(['helper_opt_in' => $data['opt_in']])->save();

        return response()->json(['helper_opt_in' => (bool) $data['opt_in']]);
    }

    /** Helper phone reports its position and push token. Used only to find nearby helpers. */
    public function ping(Request $request)
    {
        $data = $request->validate([
            'lat' => 'required|numeric|between:-90,90',
            'lng' => 'required|numeric|between:-180,180',
            'fcm_token' => 'nullable|string',
        ]);

        $request->user()->forceFill([
            'last_lat' => $data['lat'],
            'last_lng' => $data['lng'],
            'last_seen_at' => now(),
            'fcm_token' => $data['fcm_token'] ?? $request->user()->fcm_token,
        ])->save();

        return response()->json(['ok' => true]);
    }
}
