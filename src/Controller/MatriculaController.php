<?php
declare(strict_types=1);

namespace App\Controller;

use App\Service\MatriculaService;

final class MatriculaController extends CrudController
{
    public function __construct(MatriculaService $service)
    {
        parent::__construct($service, 'matriculas');
    }
}
