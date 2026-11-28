<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Model;

class Alert extends Model
{
    use HasUuids;

    protected $fillable = ['user_id', 'pseudonym', 'lat', 'lng', 'status', 'notified_count', 'ended_at'];

    public function user()
    {
        return $this->belongsTo(User::class);
    }

    public function responses()
    {
        return $this->hasMany(AlertResponse::class);
    }
}
