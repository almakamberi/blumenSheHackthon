<?php

namespace Tests\Feature;

use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Laravel\Sanctum\Sanctum;
use Tests\TestCase;

class AlertFlowTest extends TestCase
{
    use RefreshDatabase;

    private function helper(float $lat, float $lng): User
    {
        $u = User::factory()->create();
        $u->forceFill([
            'helper_opt_in' => true,
            'last_lat' => $lat,
            'last_lng' => $lng,
            'last_seen_at' => now(),
            'fcm_token' => 'token-' . $u->id,
        ])->save();

        return $u;
    }

    public function test_alert_counts_only_nearby_opted_in_helpers(): void
    {
        $sender = User::factory()->create();
        $this->helper(42.6629, 21.1655);   // about 0 m away
        $this->helper(42.6640, 21.1660);   // about 130 m away
        $this->helper(42.7500, 21.3000);   // far away

        Sanctum::actingAs($sender);
        $res = $this->postJson('/api/alerts', ['lat' => 42.6629, 'lng' => 21.1655]);

        $res->assertCreated()->assertJsonPath('phones_notified', 2)->assertJsonPath('on_the_way', 0);
    }

    public function test_helper_can_respond_and_sender_sees_it(): void
    {
        $sender = User::factory()->create();
        $helper = $this->helper(42.6629, 21.1655);

        Sanctum::actingAs($sender);
        $id = $this->postJson('/api/alerts', ['lat' => 42.6629, 'lng' => 21.1655])->json('id');

        Sanctum::actingAs($helper);
        $this->postJson("/api/alerts/$id/respond", ['status' => 'coming'])->assertOk()->assertJsonPath('on_the_way', 1);

        Sanctum::actingAs($sender);
        $this->getJson("/api/alerts/$id")->assertOk()->assertJsonPath('on_the_way', 1);
    }

    public function test_only_sender_can_end_alert_and_helper_view_closes(): void
    {
        $sender = User::factory()->create();
        $helper = $this->helper(42.6629, 21.1655);

        Sanctum::actingAs($sender);
        $id = $this->postJson('/api/alerts', ['lat' => 42.6629, 'lng' => 21.1655])->json('id');

        Sanctum::actingAs($helper);
        $this->postJson("/api/alerts/$id/end")->assertForbidden();

        Sanctum::actingAs($sender);
        $this->postJson("/api/alerts/$id/end")->assertOk()->assertJsonPath('status', 'ended');

        Sanctum::actingAs($helper);
        $this->getJson("/api/alerts/$id/helper")->assertStatus(410);
    }

    public function test_pin_check(): void
    {
        $this->postJson('/api/register', [
            'name' => 'Test', 'email' => 't@example.com', 'password' => 'password123', 'pin' => '1234',
        ])->assertCreated();

        $token = $this->postJson('/api/login', ['email' => 't@example.com', 'password' => 'password123'])->json('token');

        $this->withToken($token)->postJson('/api/pin/verify', ['pin' => '1234'])->assertOk();
        $this->withToken($token)->postJson('/api/pin/verify', ['pin' => '0000'])->assertStatus(422);
    }
}
