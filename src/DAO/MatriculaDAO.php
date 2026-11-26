<?php
declare(strict_types=1);

namespace App\DAO;

use App\Model\Matricula;
use PDO;

final class MatriculaDAO extends AbstractDAO
{
    protected const TABLE = 'matricula';
    protected const FIELDS = ['aluno_id', 'curso_id', 'data_matricula', 'status', 'observacao'];

    protected function serialize(array $row): array
    {
        return Matricula::fromRow($row)->toArray();
    }

    /** A locking read sees committed changes even under MySQL REPEATABLE READ. */
    public function countActiveForCourse(int $cursoId, ?int $excludeId = null): int
    {
        $sql = "SELECT id FROM matricula WHERE curso_id = :curso_id AND status = 'ATIVA'";
        $params = ['curso_id' => $cursoId];
        if ($excludeId !== null) {
            $sql .= ' AND id <> :exclude_id';
            $params['exclude_id'] = $excludeId;
        }
        $statement = $this->pdo->prepare($sql . ' FOR UPDATE');
        $statement->execute($params);
        return count($statement->fetchAll(PDO::FETCH_COLUMN));
    }
}
