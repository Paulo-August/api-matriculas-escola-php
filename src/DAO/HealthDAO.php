<?php
declare(strict_types=1);

namespace App\DAO;

use PDO;

final class HealthDAO
{
    public function __construct(private readonly PDO $pdo) {}

    public function checkSchema(): void
    {
        foreach (['aluno', 'curso', 'matricula'] as $table) {
            $this->pdo->query('SELECT id FROM ' . $table . ' LIMIT 0');
        }
    }
}
