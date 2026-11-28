<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    public function up(): void
    {
        Schema::create('alerts', function (Blueprint $table) {
            $table->uuid('id')->primary();
            $table->foreignId('user_id')->constrained()->cascadeOnDelete();
            $table->string('pseudonym');
            $table->decimal('lat', 10, 7);
            $table->decimal('lng', 10, 7);
            $table->string('status')->default('active');
            $table->unsignedInteger('notified_count')->default(0);
            $table->timestamp('ended_at')->nullable();
            $table->timestamps();
        });

        Schema::create('alert_responses', function (Blueprint $table) {
            $table->id();
            $table->foreignUuid('alert_id')->constrained('alerts')->cascadeOnDelete();
            $table->foreignId('user_id')->constrained()->cascadeOnDelete();
            $table->string('status');
            $table->timestamps();
            $table->unique(['alert_id', 'user_id']);
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('alert_responses');
        Schema::dropIfExists('alerts');
    }
};
