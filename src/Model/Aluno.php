<?php

declare(strict_types=1);

namespace App\Model;

final readonly class Aluno
{
    public function __construct(
        public int $id,
        public string $nome,
        public string $cpf,
        public string $email,
        public ?string $telefone,
        public string $dataNascimento,
        public bool $ativo,
    ) {
    }

    public static function fromRow(array $row): self
    {
        return new self(
            (int) $row['id'],
            $row['nome'],
            $row['cpf'],
            $row['email'],
            $row['telefone'],
            $row['data_nascimento'],
            (bool) $row['ativo'],
        );
    }

    public function toArray(): array
    {
        return [
            'id' => $this->id,
            'nome' => $this->nome,
            'cpf' => $this->cpf,
            'email' => $this->email,
            'telefone' => $this->telefone,
            'data_nascimento' => $this->dataNascimento,
            'ativo' => $this->ativo,
        ];
    }
}
