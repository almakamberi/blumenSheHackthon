<?php

use App\Http\Controllers\AlertController;
use App\Http\Controllers\AuthController;
use App\Http\Controllers\HelperController;
use Illuminate\Support\Facades\Route;

Route::post('/register', [AuthController::class, 'register']);
Route::post('/login', [AuthController::class, 'login']);

Route::middleware('auth:sanctum')->group(function () {
    Route::post('/pin/verify', [AuthController::class, 'verifyPin']);

    Route::post('/helper/opt-in', [HelperController::class, 'optIn']);
    Route::post('/helper/ping', [HelperController::class, 'ping']);

    Route::post('/alerts', [AlertController::class, 'store']);
    Route::get('/alerts/{alert}', [AlertController::class, 'show']);
    Route::get('/alerts/{alert}/helper', [AlertController::class, 'helperView']);
    Route::post('/alerts/{alert}/respond', [AlertController::class, 'respond']);
    Route::post('/alerts/{alert}/end', [AlertController::class, 'end']);
});
