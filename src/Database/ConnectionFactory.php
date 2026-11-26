<?php
declare(strict_types=1);

namespace App\Database;

use App\Config\Env;
use PDO;
use RuntimeException;

final class ConnectionFactory
{
    public static function create(): PDO
    {
        $host = Env::get('DB_HOST', '127.0.0.1');
        $port = Env::get('DB_PORT', '3306');
        $database = Env::get('DB_DATABASE', 'escola_matriculas');
        if (!preg_match('/^[a-zA-Z0-9_.:-]+$/', $host)
            || !preg_match('/^[a-zA-Z0-9_]+$/', $database)
            || !ctype_digit($port) || (int) $port < 1 || (int) $port > 65535) {
            throw new RuntimeException('Configuração de banco inválida.');
        }
        return new PDO(
            "mysql:host={$host};port={$port};dbname={$database};charset=utf8mb4",
            Env::get('DB_USERNAME', 'escola'),
            Env::get('DB_PASSWORD'),
            [
                PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
                PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
                PDO::ATTR_EMULATE_PREPARES => false,
                PDO::ATTR_STRINGIFY_FETCHES => false,
                PDO::ATTR_TIMEOUT => 5,
            ]
        );
    }
}
