<?php
declare(strict_types=1);

namespace App\Service;

use App\DAO\AbstractDAO;
use App\Database\TransactionManager;
use App\Exception\ApiException;

abstract class AbstractService implements CrudServiceInterface
{
    public function __construct(
        protected readonly AbstractDAO $dao,
        protected readonly TransactionManager $transactions,
    ) {
    }

    abstract protected function validate(array $data, bool $partial): array;

    public function list(int $page, int $perPage): array
    {
        if ($page < 1 || $page > 1000000 || $perPage < 1 || $perPage > 100) {
            throw new ApiException(422, 'validation_error', 'Paginação inválida. Use page entre 1 e 1000000 e per_page entre 1 e 100.');
        }
        return $this->dao->paginate($page, $perPage);
    }

    public function find(int $id): array
    {
        return $this->requireRecord($id);
    }

    public function create(array $data): array
    {
        $validated = $this->validate($data, false);
        return $this->transactions->run(function () use ($validated): array {
            $this->beforeWrite($validated, null);
            $id = $this->dao->create($validated);
            return $this->requireRecord($id);
        });
    }

    public function update(int $id, array $data, bool $partial = false): array
    {
        $validated = $this->validate($data, $partial);
        return $this->transactions->run(function () use ($id, $validated, $partial): array {
            $current = $this->requireRecord($id, true);
            $candidate = $partial ? array_replace($current, $validated) : $validated;
            $this->beforeWrite($candidate, $id);
            $this->dao->update($id, $validated);
            return $this->requireRecord($id);
        });
    }

    public function delete(int $id): void
    {
        $this->transactions->run(function () use ($id): void {
            $this->requireRecord($id, true);
            $this->dao->delete($id);
        });
    }

    protected function requireRecord(int $id, bool $lock = false): array
    {
        $record = $this->dao->find($id, $lock);
        if ($record === null) {
            throw new ApiException(404, 'not_found', 'Registro não encontrado.');
        }
        return $record;
    }

    /** Called inside a transaction, after locking the updated record. */
    protected function beforeWrite(array $candidate, ?int $id): void
    {
    }
}
