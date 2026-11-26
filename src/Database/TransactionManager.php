<?php
declare(strict_types=1);

namespace App\Database;

use App\Exception\ApiException;
use PDO;
use PDOException;
use Throwable;

/** Keeps transaction control outside DAOs and never exposes SQL errors to clients. */
final class TransactionManager
{
    public function __construct(private readonly PDO $pdo)
    {
    }

    public function run(callable $operation): mixed
    {
        for ($attempt = 1; $attempt <= 3; $attempt++) {
            try {
                $this->pdo->beginTransaction();
                $result = $operation();
                $this->pdo->commit();
                return $result;
            } catch (Throwable $exception) {
                if ($this->pdo->inTransaction()) {
                    $this->pdo->rollBack();
                }
                if (!$exception instanceof PDOException) {
                    throw $exception;
                }
                $driverCode = (int) ($exception->errorInfo[1] ?? 0);
                if (in_array($driverCode, [1205, 1213], true)) {
                    if ($attempt < 3) {
                        usleep(10000 * $attempt);
                        continue;
                    }
                    throw new ApiException(409, 'concurrent_change', 'Houve uma alteração simultânea. Tente novamente.');
                }
                if ($driverCode === 1062) {
                    throw new ApiException(409, 'duplicate_record', 'Já existe um registro com estes dados únicos (CPF, e-mail ou par aluno/curso).');
                }
                if (in_array($driverCode, [1451, 1452], true)) {
                    throw new ApiException(409, 'referenced_record', 'O registro possui vínculos ou uma referência informada não existe.');
                }
                throw $exception;
            }
        }
        throw new ApiException(409, 'concurrent_change', 'Tente novamente.');
    }
}
