<?php
declare(strict_types=1);

namespace App\Service;

use App\DAO\AlunoDAO;
use App\Database\TransactionManager;
use App\Validation\Validator;

final class AlunoService extends AbstractService
{
    public function __construct(AlunoDAO $dao, TransactionManager $transactions)
    {
        parent::__construct($dao, $transactions);
    }

    protected function validate(array $data, bool $partial): array
    {
        return Validator::aluno($data, $partial);
    }
}
