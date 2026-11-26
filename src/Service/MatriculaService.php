<?php
declare(strict_types=1);

namespace App\Service;

use App\DAO\AlunoDAO;
use App\DAO\CursoDAO;
use App\DAO\MatriculaDAO;
use App\Database\TransactionManager;
use App\Exception\ApiException;
use App\Validation\Validator;

final class MatriculaService extends AbstractService
{
    public function __construct(
        private readonly MatriculaDAO $matriculas,
        private readonly AlunoDAO $alunos,
        private readonly CursoDAO $cursos,
        TransactionManager $transactions,
    ) {
        parent::__construct($matriculas, $transactions);
    }

    protected function validate(array $data, bool $partial): array
    {
        return Validator::matricula($data, $partial);
    }

    protected function beforeWrite(array $candidate, ?int $id): void
    {
        $aluno = $this->alunos->find($candidate['aluno_id'], true);
        if ($aluno === null) {
            throw new ApiException(404, 'student_not_found', 'Aluno não encontrado.');
        }
        // Every enrollment writer serializes the capacity check on this course row.
        $curso = $this->cursos->find($candidate['curso_id'], true);
        if ($curso === null) {
            throw new ApiException(404, 'course_not_found', 'Curso não encontrado.');
        }
        if ($candidate['status'] !== 'ATIVA') {
            return;
        }
        if (!$aluno['ativo'] || !$curso['ativo']) {
            throw new ApiException(409, 'inactive_reference', 'Uma matrícula ativa exige aluno e curso ativos.');
        }
        if ($this->matriculas->countActiveForCourse($curso['id'], $id) >= $curso['vagas']) {
            throw new ApiException(409, 'course_full', 'Não há vagas disponíveis neste curso.');
        }
    }
}
