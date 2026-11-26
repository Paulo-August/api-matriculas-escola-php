<?php

declare(strict_types=1);

namespace App\Model;

final readonly class Curso
{
    public function __construct(
        public int $id,
        public string $nome,
        public ?string $descricao,
        public int $cargaHoraria,
        public int $vagas,
        public bool $ativo,
    ) {
    }

    public static function fromRow(array $row): self
    {
        return new self(
            (int) $row['id'],
            $row['nome'],
            $row['descricao'],
            (int) $row['carga_horaria'],
            (int) $row['vagas'],
            (bool) $row['ativo'],
        );
    }

    public function toArray(): array
    {
        return [
            'id' => $this->id,
            'nome' => $this->nome,
            'descricao' => $this->descricao,
            'carga_horaria' => $this->cargaHoraria,
            'vagas' => $this->vagas,
            'ativo' => $this->ativo,
        ];
    }
}
