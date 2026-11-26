<?php
declare(strict_types=1);

namespace App\Controller;

use App\Service\CursoService;

final class CursoController extends CrudController
{
    public function __construct(CursoService $service)
    {
        parent::__construct($service, 'cursos');
    }
}
