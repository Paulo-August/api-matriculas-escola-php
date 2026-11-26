<?php
declare(strict_types=1);

namespace App\Http;

final class JsonResponse
{
    public static function send(mixed $body, int $status = 200, array $headers = []): void
    {
        // Codifique antes dos headers: falhas de serialização podem virar um erro 500 limpo.
        $encoded = $status === 204 ? '' : json_encode($body, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES | JSON_THROW_ON_ERROR);
        http_response_code($status);
        header('X-Content-Type-Options: nosniff');
        header('Cache-Control: no-store');
        if ($status !== 204) {
            header('Content-Type: application/json; charset=utf-8');
        }
        foreach ($headers as $name => $value) {
            header($name . ': ' . $value);
        }
        if (($_SERVER['REQUEST_METHOD'] ?? 'GET') !== 'HEAD') {
            echo $encoded;
        }
    }
}
