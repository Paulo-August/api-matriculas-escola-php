<?php
declare(strict_types=1);

namespace App\Service;

use App\DAO\CursoDAO;
use App\DAO\MatriculaDAO;
use App\Database\TransactionManager;
use App\Exception\ApiException;
use App\Validation\Validator;

final class CursoService extends AbstractService
{
    public function __construct(
        CursoDAO $dao,
        private readonly MatriculaDAO $matriculas,
        TransactionManager $transactions,
    ) {
        parent::__construct($dao, $transactions);
    }

    protected function validate(array $data, bool $partial): array
    {
        return Validator::curso($data, $partial);
    }

    protected function beforeWrite(array $candidate, ?int $id): void
    {
        if ($id !== null && $candidate['vagas'] < $this->matriculas->countActiveForCourse($id)) {
            throw new ApiException(409, 'capacity_conflict', 'As vagas não podem ser menores que a quantidade de matrículas ativas.');
        }
    }
}
