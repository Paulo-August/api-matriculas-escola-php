<?php
declare(strict_types=1);

namespace App\Http;

use App\Exception\ApiException;
use JsonException;
use stdClass;

final class Request
{
    private const MAX_BODY_BYTES = 1048576;

    public static function json(): array
    {
        $contentType = strtolower(trim(explode(';', $_SERVER['CONTENT_TYPE'] ?? '')[0]));
        if ($contentType !== 'application/json') {
            throw new ApiException(415, 'unsupported_media_type', 'Envie Content-Type: application/json.');
        }
        $body = file_get_contents('php://input', false, null, 0, self::MAX_BODY_BYTES + 1);
        if ($body === false || $body === '') {
            throw new ApiException(400, 'invalid_json', 'O corpo deve conter um objeto JSON.');
        }
        if (strlen($body) > self::MAX_BODY_BYTES) {
            throw new ApiException(413, 'payload_too_large', 'O corpo excede o limite de 1 MiB.');
        }
        try {
            $data = json_decode($body, false, 32, JSON_THROW_ON_ERROR);
        } catch (JsonException) {
            throw new ApiException(400, 'invalid_json', 'JSON inválido.');
        }
        if (!$data instanceof stdClass) {
            throw new ApiException(400, 'invalid_json', 'O corpo deve ser um objeto JSON, não uma lista ou valor simples.');
        }
        return (array) $data;
    }

    public static function pagination(): array
    {
        $unknown = array_diff(array_keys($_GET), ['page', 'per_page']);
        if ($unknown !== []) {
            throw new ApiException(422, 'validation_error', 'Parâmetros de consulta desconhecidos.');
        }
        return [self::positiveInteger($_GET['page'] ?? '1', 'page', 1000000),
            self::positiveInteger($_GET['per_page'] ?? '20', 'per_page', 100)];
    }

    public static function positiveInteger(mixed $value, string $field, int $max): int
    {
        if (!is_string($value) || !preg_match('/^[1-9][0-9]*$/D', $value)
            || strlen($value) > strlen((string) $max) || (int) $value > $max) {
            throw new ApiException(422, 'validation_error', 'Parâmetro inválido.',
                [$field => "Informe um inteiro entre 1 e {$max}."]);
        }
        return (int) $value;
    }
}
