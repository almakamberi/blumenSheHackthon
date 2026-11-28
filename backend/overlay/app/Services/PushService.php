<?php

namespace App\Services;

use Illuminate\Support\Facades\Log;

/**
 * Sends push notifications through Firebase Cloud Messaging.
 * Text is deliberately neutral so a lock screen reveals nothing.
 * Without Firebase credentials it only logs, so the API still works in development.
 */
class PushService
{
    public function send(string $token, array $data): bool
    {
        $credentials = config('firebase.projects.app.credentials') ?? env('FIREBASE_CREDENTIALS');

        if (! $credentials || ! class_exists(\Kreait\Firebase\Factory::class)) {
            Log::info('Push skipped (no Firebase credentials)', ['data' => $data]);
            return false;
        }

        try {
            $messaging = app('firebase.messaging');
            $message = \Kreait\Firebase\Messaging\CloudMessage::withTarget('token', $token)
                ->withNotification(\Kreait\Firebase\Messaging\Notification::create('b.lumen', 'You have a new message'))
                ->withData(array_map('strval', $data))
                ->withHighestPossiblePriority();
            $messaging->send($message);
            return true;
        } catch (\Throwable $e) {
            Log::warning('Push failed', ['error' => $e->getMessage()]);
            return false;
        }
    }
}
