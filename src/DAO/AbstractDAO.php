<?php
declare(strict_types=1);

namespace App\DAO;

use InvalidArgumentException;
use PDO;

abstract class AbstractDAO
{
    /** Identifiers are hard-coded by subclasses, never taken from a request. */
    protected const TABLE = '';
    protected const FIELDS = [];

    public function __construct(protected readonly PDO $pdo)
    {
    }

    abstract protected function serialize(array $row): array;

    public function find(int $id, bool $lock = false): ?array
    {
        $sql = 'SELECT * FROM ' . static::TABLE . ' WHERE id = :id' . ($lock ? ' FOR UPDATE' : '');
        $statement = $this->pdo->prepare($sql);
        $statement->execute(['id' => $id]);
        $row = $statement->fetch(PDO::FETCH_ASSOC);
        return $row === false ? null : $this->serialize($row);
    }

    public function paginate(int $page, int $perPage): array
    {
        $statement = $this->pdo->prepare('SELECT * FROM ' . static::TABLE . ' ORDER BY id LIMIT :limit OFFSET :offset');
        $statement->bindValue(':limit', $perPage, PDO::PARAM_INT);
        $statement->bindValue(':offset', ($page - 1) * $perPage, PDO::PARAM_INT);
        $statement->execute();
        $rows = array_map(fn (array $row): array => $this->serialize($row), $statement->fetchAll(PDO::FETCH_ASSOC));
        $total = (int) $this->pdo->query('SELECT COUNT(*) FROM ' . static::TABLE)->fetchColumn();
        return ['data' => $rows, 'meta' => [
            'page' => $page,
            'per_page' => $perPage,
            'total' => $total,
            'total_pages' => (int) ceil($total / $perPage),
        ]];
    }

    public function create(array $data): int
    {
        $this->checkFields($data);
        $columns = array_keys($data);
        $sql = 'INSERT INTO ' . static::TABLE . ' (' . implode(', ', $columns) . ') VALUES (:' . implode(', :', $columns) . ')';
        $statement = $this->pdo->prepare($sql);
        $this->bindData($statement, $data);
        $statement->execute();
        return (int) $this->pdo->lastInsertId();
    }

    public function update(int $id, array $data): void
    {
        $this->checkFields($data);
        $assignments = array_map(static fn (string $column): string => $column . ' = :' . $column, array_keys($data));
        $statement = $this->pdo->prepare('UPDATE ' . static::TABLE . ' SET ' . implode(', ', $assignments) . ' WHERE id = :record_id');
        $this->bindData($statement, $data);
        $statement->bindValue(':record_id', $id, PDO::PARAM_INT);
        $statement->execute();
    }

    public function delete(int $id): void
    {
        $statement = $this->pdo->prepare('DELETE FROM ' . static::TABLE . ' WHERE id = :id');
        $statement->execute(['id' => $id]);
    }

    private function checkFields(array $data): void
    {
        if ($data === [] || array_diff(array_keys($data), static::FIELDS) !== []) {
            throw new InvalidArgumentException('Colunas inválidas para esta entidade.');
        }
    }

    private function bindData(\PDOStatement $statement, array $data): void
    {
        foreach ($data as $key => $value) {
            $type = match (true) {
                $value === null => PDO::PARAM_NULL,
                is_bool($value) => PDO::PARAM_BOOL,
                is_int($value) => PDO::PARAM_INT,
                default => PDO::PARAM_STR,
            };
            $statement->bindValue(':' . $key, $value, $type);
        }
    }
}
