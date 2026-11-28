<?php

namespace App\Http\Controllers;

use App\Models\User;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Hash;
use Illuminate\Validation\ValidationException;

class AuthController extends Controller
{
    public function register(Request $request)
    {
        $data = $request->validate([
            'name' => 'required|string|max:100',
            'email' => 'required|email|unique:users',
            'password' => 'required|string|min:8',
            'pin' => 'required|digits:4',
        ]);

        $user = User::create([
            'name' => $data['name'],
            'email' => $data['email'],
            'password' => Hash::make($data['password']),
        ]);
        $user->forceFill(['pin_hash' => Hash::make($data['pin'])])->save();

        return response()->json([
            'token' => $user->createToken('mobile')->plainTextToken,
            'user' => $user->only(['id', 'name', 'email']),
        ], 201);
    }

    public function login(Request $request)
    {
        $data = $request->validate([
            'email' => 'required|email',
            'password' => 'required|string',
        ]);

        $user = User::where('email', $data['email'])->first();
        if (! $user || ! Hash::check($data['password'], $user->password)) {
            throw ValidationException::withMessages(['email' => 'Email or password is wrong.']);
        }

        return response()->json([
            'token' => $user->createToken('mobile')->plainTextToken,
            'user' => $user->only(['id', 'name', 'email']),
        ]);
    }

    public function verifyPin(Request $request)
    {
        $data = $request->validate(['pin' => 'required|digits:4']);
        $ok = Hash::check($data['pin'], $request->user()->pin_hash ?? '');

        return response()->json(['valid' => $ok], $ok ? 200 : 422);
    }
}
