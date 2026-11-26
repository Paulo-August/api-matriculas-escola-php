<?php
declare(strict_types=1);

use App\Controller\AlunoController;
use App\Controller\CursoController;
use App\Controller\MatriculaController;
use App\DAO\AlunoDAO;
use App\DAO\CursoDAO;
use App\DAO\HealthDAO;
use App\DAO\MatriculaDAO;
use App\Database\ConnectionFactory;
use App\Database\TransactionManager;
use App\Exception\ApiException;
use App\Http\JsonResponse;
use App\Http\Router;
use App\Service\AlunoService;
use App\Service\CursoService;
use App\Service\MatriculaService;

ini_set('display_errors', '0');
error_reporting(E_ALL);

try {
    require dirname(__DIR__) . '/bootstrap.php';
    $router = new Router();
    $router->add('GET', '~^/$~D', static fn () => JsonResponse::send(['data' => [
        'name' => 'API de Matrículas Escolares',
        'version' => '1.0.0',
        'resources' => ['/api/alunos', '/api/cursos', '/api/matriculas'],
    ]]));
    $router->add('GET', '~^/health$~D', static fn () => JsonResponse::send(['data' => ['status' => 'ok']]));
    $router->add('GET', '~^/health/ready$~D', static function (): void {
        try {
            (new HealthDAO(ConnectionFactory::create()))->checkSchema();
        } catch (Throwable) {
            throw new ApiException(503, 'database_unavailable', 'Banco de dados indisponível ou não inicializado.');
        }
        JsonResponse::send(['data' => ['status' => 'ready']]);
    });

    // Conexão tardia: saúde, URLs inválidas e métodos inválidos funcionam sem banco.
    $controllers = [];
    $controllerFor = static function (string $resource) use (&$controllers): object {
        if ($controllers === []) {
            $pdo = ConnectionFactory::create();
            $alunoDao = new AlunoDAO($pdo);
            $cursoDao = new CursoDAO($pdo);
            $matriculaDao = new MatriculaDAO($pdo);
            $tx = new TransactionManager($pdo);
            $controllers = [
                'alunos' => new AlunoController(new AlunoService($alunoDao, $tx)),
                'cursos' => new CursoController(new CursoService($cursoDao, $matriculaDao, $tx)),
                'matriculas' => new MatriculaController(new MatriculaService($matriculaDao, $alunoDao, $cursoDao, $tx)),
            ];
        }
        return $controllers[$resource];
    };
    foreach (['alunos', 'cursos', 'matriculas'] as $resource) {
        $collection = '~^/api/' . $resource . '$~D';
        $item = '~^/api/' . $resource . '/([0-9]+)$~D';
        $router->add('GET', $collection, static fn () => $controllerFor($resource)->index());
        $router->add('POST', $collection, static fn () => $controllerFor($resource)->store());
        $router->add('GET', $item, static fn (string $id) => $controllerFor($resource)->show($id));
        $router->add('PUT', $item, static fn (string $id) => $controllerFor($resource)->update($id));
        $router->add('PATCH', $item, static fn (string $id) => $controllerFor($resource)->update($id, true));
        $router->add('DELETE', $item, static fn (string $id) => $controllerFor($resource)->destroy($id));
    }
    $router->dispatch($_SERVER['REQUEST_METHOD'] ?? 'GET', $_SERVER['REQUEST_URI'] ?? '/');
} catch (ApiException $exception) {
    JsonResponse::send(['error' => [
        'code' => $exception->errorCode,
        'message' => $exception->getMessage(),
        'details' => (object) $exception->details,
    ]], $exception->status);
} catch (Throwable $exception) {
    // O cliente nunca recebe SQL, credenciais, caminhos ou stack traces.
    error_log('API failure: ' . $exception::class . ' (code ' . $exception->getCode() . ')');
    http_response_code(500);
    header('Content-Type: application/json; charset=utf-8');
    header('X-Content-Type-Options: nosniff');
    header('Cache-Control: no-store');
    echo '{"error":{"code":"internal_error","message":"Erro interno ao processar a solicitação.","details":{}}}';
}
