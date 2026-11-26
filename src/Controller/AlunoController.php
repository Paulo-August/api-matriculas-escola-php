<?php
declare(strict_types=1);

namespace App\Controller;

use App\Service\AlunoService;

final class AlunoController extends CrudController
{
    public function __construct(AlunoService $service)
    {
        parent::__construct($service, 'alunos');
    }
}
