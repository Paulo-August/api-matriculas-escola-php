<?php
declare(strict_types=1);

namespace App\Controller;

use App\Http\JsonResponse;
use App\Http\Request;
use App\Service\CrudServiceInterface;

abstract class CrudController
{
    public function __construct(
        private readonly CrudServiceInterface $service,
        private readonly string $resource
    ) {}

    public function index(): void
    {
        [$page, $perPage] = Request::pagination();
        JsonResponse::send($this->service->list($page, $perPage));
    }

    public function show(string $id): void
    {
        JsonResponse::send(['data' => $this->service->find($this->id($id))]);
    }

    public function store(): void
    {
        $record = $this->service->create(Request::json());
        JsonResponse::send(['data' => $record], 201, ['Location' => '/api/' . $this->resource . '/' . $record['id']]);
    }

    public function update(string $id, bool $partial = false): void
    {
        JsonResponse::send(['data' => $this->service->update($this->id($id), Request::json(), $partial)]);
    }

    public function destroy(string $id): void
    {
        $this->service->delete($this->id($id));
        JsonResponse::send(null, 204);
    }

    private function id(string $id): int
    {
        return Request::positiveInteger($id, 'id', 4294967295);
    }
}
