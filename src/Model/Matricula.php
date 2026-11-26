<?php

declare(strict_types=1);

namespace App\Model;

final readonly class Matricula
{
    public function __construct(
        public int $id,
        public int $alunoId,
        public int $cursoId,
        public string $dataMatricula,
        public string $status,
        public ?string $observacao,
    ) {
    }

    public static function fromRow(array $row): self
    {
        return new self(
            (int) $row['id'],
            (int) $row['aluno_id'],
            (int) $row['curso_id'],
            $row['data_matricula'],
            $row['status'],
            $row['observacao'],
        );
    }

    public function toArray(): array
    {
        return [
            'id' => $this->id,
            'aluno_id' => $this->alunoId,
            'curso_id' => $this->cursoId,
            'data_matricula' => $this->dataMatricula,
            'status' => $this->status,
            'observacao' => $this->observacao,
        ];
    }
}
