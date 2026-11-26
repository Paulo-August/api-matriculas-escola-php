<?php
declare(strict_types=1);

namespace App\Http;

use App\Exception\ApiException;

final class Router
{
    private array $routes = [];

    public function add(string $method, string $pattern, callable $handler): void
    {
        $this->routes[] = [$method, $pattern, $handler];
    }

    public function dispatch(string $method, string $uri): void
    {
        $path = parse_url($uri, PHP_URL_PATH);
        if (!is_string($path)) {
            throw new ApiException(400, 'invalid_url', 'URL inválida.');
        }
        $path = rtrim($path, '/') ?: '/';
        $allowed = [];
        foreach ($this->routes as [$routeMethod, $pattern, $handler]) {
            if (preg_match($pattern, $path, $matches) !== 1) {
                continue;
            }
            $allowed[] = $routeMethod;
            if ($method === $routeMethod) {
                array_shift($matches);
                $handler(...$matches);
                return;
            }
        }
        if ($allowed !== []) {
            header('Allow: ' . implode(', ', array_merge($allowed, ['OPTIONS'])));
            if ($method === 'OPTIONS') {
                JsonResponse::send(null, 204);
                return;
            }
            throw new ApiException(405, 'method_not_allowed', 'Método não permitido para este endpoint.');
        }
        throw new ApiException(404, 'not_found', 'Endpoint não encontrado.');
    }
}
