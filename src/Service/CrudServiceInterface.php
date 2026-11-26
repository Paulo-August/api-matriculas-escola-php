<?php
declare(strict_types=1);

namespace App\Service;

interface CrudServiceInterface
{
    public function list(int $page, int $perPage): array;
    public function find(int $id): array;
    public function create(array $data): array;
    public function update(int $id, array $data, bool $partial = false): array;
    public function delete(int $id): void;
}
