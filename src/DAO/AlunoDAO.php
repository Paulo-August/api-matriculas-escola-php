<?php
declare(strict_types=1);

namespace App\DAO;

use App\Model\Aluno;

final class AlunoDAO extends AbstractDAO
{
    protected const TABLE = 'aluno';
    protected const FIELDS = ['nome', 'cpf', 'email', 'telefone', 'data_nascimento', 'ativo'];

    protected function serialize(array $row): array
    {
        return Aluno::fromRow($row)->toArray();
    }
}
