<?php
declare(strict_types=1);

namespace App\DAO;

use App\Model\Curso;

final class CursoDAO extends AbstractDAO
{
    protected const TABLE = 'curso';
    protected const FIELDS = ['nome', 'descricao', 'carga_horaria', 'vagas', 'ativo'];

    protected function serialize(array $row): array
    {
        return Curso::fromRow($row)->toArray();
    }
}
