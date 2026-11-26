<?php

declare(strict_types=1);

namespace App\Validation;

use App\Exception\ApiException;
use DateTimeImmutable;

/** Validates writable fields independently of HTTP and persistence. */
final class Validator
{
    public static function aluno(array $data, bool $partial = false): array
    {
        return self::validate($data, [
            'nome' => ['type' => 'string', 'min' => 2, 'max' => 120, 'required' => true],
            'cpf' => ['type' => 'cpf', 'required' => true],
            'email' => ['type' => 'email', 'max' => 120, 'required' => true],
            'telefone' => ['type' => 'string', 'max' => 20, 'nullable' => true, 'default' => null],
            'data_nascimento' => ['type' => 'date', 'required' => true],
            'ativo' => ['type' => 'bool', 'default' => true],
        ], $partial);
    }

    public static function curso(array $data, bool $partial = false): array
    {
        return self::validate($data, [
            'nome' => ['type' => 'string', 'min' => 2, 'max' => 100, 'required' => true],
            'descricao' => ['type' => 'string', 'max' => 500, 'nullable' => true, 'default' => null],
            'carga_horaria' => ['type' => 'int', 'min' => 1, 'max' => 100000, 'required' => true],
            'vagas' => ['type' => 'int', 'min' => 0, 'max' => 100000, 'required' => true],
            'ativo' => ['type' => 'bool', 'default' => true],
        ], $partial);
    }

    public static function matricula(array $data, bool $partial = false): array
    {
        return self::validate($data, [
            'aluno_id' => ['type' => 'int', 'min' => 1, 'max' => 4294967295, 'required' => true],
            'curso_id' => ['type' => 'int', 'min' => 1, 'max' => 4294967295, 'required' => true],
            'data_matricula' => ['type' => 'date', 'default' => date('Y-m-d')],
            'status' => ['type' => 'enum', 'values' => ['ATIVA', 'CONCLUIDA', 'CANCELADA'], 'default' => 'ATIVA'],
            'observacao' => ['type' => 'string', 'max' => 500, 'nullable' => true, 'default' => null],
        ], $partial);
    }

    private static function validate(array $data, array $schema, bool $partial): array
    {
        $errors = [];
        $result = [];

        if ($partial && $data === []) {
            $errors['body'] = 'Informe ao menos um campo para atualizar.';
        }

        foreach ($data as $key => $_value) {
            if (!array_key_exists($key, $schema)) {
                $errors[$key] = 'Campo desconhecido ou não editável.';
            }
        }

        foreach ($schema as $key => $rule) {
            if (!array_key_exists($key, $data)) {
                if (!$partial) {
                    if ($rule['required'] ?? false) {
                        $errors[$key] = 'Campo obrigatório.';
                    } else {
                        $result[$key] = $rule['default'];
                    }
                }
                continue;
            }

            $value = $data[$key];
            if ($value === null && ($rule['nullable'] ?? false)) {
                $result[$key] = null;
                continue;
            }

            $error = self::field($value, $rule);
            if ($error !== null) {
                $errors[$key] = $error;
            } else {
                $result[$key] = $value;
            }
        }

        if ($errors !== []) {
            throw new ApiException(422, 'validation_error', 'Dados inválidos.', $errors);
        }

        return $result;
    }

    private static function field(mixed &$value, array $rule): ?string
    {
        if ($rule['type'] === 'bool') {
            return is_bool($value) ? null : 'Informe true ou false como booleano JSON.';
        }

        if ($rule['type'] === 'int') {
            if (!is_int($value)) {
                return 'Informe um número inteiro JSON.';
            }
            return $value >= $rule['min'] && $value <= $rule['max']
                ? null
                : "Informe um inteiro entre {$rule['min']} e {$rule['max']}.";
        }

        if (!is_string($value)) {
            return 'Informe um texto JSON.';
        }
        $value = trim($value);
        $length = preg_match_all('/./us', $value);
        if ($length === false) {
            return 'Informe um texto UTF-8 válido.';
        }

        if (isset($rule['min']) && $length < $rule['min']) {
            return "Informe ao menos {$rule['min']} caracteres.";
        }
        if (isset($rule['max']) && $length > $rule['max']) {
            return "Informe no máximo {$rule['max']} caracteres.";
        }

        return match ($rule['type']) {
            'string' => null,
            'email' => self::email($value),
            'cpf' => self::cpf($value),
            'date' => self::date($value),
            'enum' => in_array($value, $rule['values'], true)
                ? null : 'Valores aceitos: ' . implode(', ', $rule['values']) . '.',
        };
    }

    private static function email(string &$value): ?string
    {
        $value = strtolower($value);
        return filter_var($value, FILTER_VALIDATE_EMAIL) !== false
            ? null : 'Informe um e-mail válido.';
    }

    private static function cpf(string &$value): ?string
    {
        if (!preg_match('/^(?:[0-9]{11}|[0-9]{3}\.[0-9]{3}\.[0-9]{3}-[0-9]{2})$/D', $value)) {
            return 'Informe um CPF válido, com 11 dígitos ou no formato 000.000.000-00.';
        }

        $value = str_replace(['.', '-'], '', $value);
        if (preg_match('/^([0-9])\1{10}$/D', $value)) {
            return 'CPF inválido.';
        }
        for ($position = 9; $position <= 10; $position++) {
            $sum = 0;
            for ($index = 0; $index < $position; $index++) {
                $sum += (int) $value[$index] * ($position + 1 - $index);
            }
            $digit = (10 * $sum) % 11;
            if ($digit === 10) {
                $digit = 0;
            }
            if ((int) $value[$position] !== $digit) {
                return 'CPF inválido.';
            }
        }
        return null;
    }

    private static function date(string $value): ?string
    {
        if (!preg_match('/^[0-9]{4}-[0-9]{2}-[0-9]{2}$/D', $value)) {
            return 'Use uma data válida no formato YYYY-MM-DD.';
        }
        $date = DateTimeImmutable::createFromFormat('!Y-m-d', $value);
        if (!$date || $date->format('Y-m-d') !== $value || $value < '1000-01-01') {
            return 'Informe uma data válida a partir de 1000-01-01.';
        }
        return $value <= date('Y-m-d') ? null : 'A data não pode estar no futuro.';
    }
}
