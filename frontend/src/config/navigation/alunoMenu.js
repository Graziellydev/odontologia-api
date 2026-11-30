import { BookOpen, ClipboardCheck, ClipboardList, LayoutDashboard, UsersRound } from 'lucide-react';

export const alunoMenu = [
  {
    label: 'ÁREA DO ALUNO',
    items: [
      { key: 'metas', label: 'Painel de metas', icon: LayoutDashboard, path: '/aluno/dashboard' },
      { key: 'pacientes-turno', label: 'Pacientes do turno', icon: UsersRound, path: '/aluno/pacientes-turno' },
      { key: 'solicitar', label: 'Solicitar paciente', icon: BookOpen, path: '/aluno/solicitar' },
      { key: 'historico', label: 'Minhas requisições', icon: ClipboardList, path: '/aluno/historico' },
      { key: 'encerrar', label: 'Encerrar atendimento', icon: ClipboardCheck, path: '/aluno/encerrar' },
    ],
  },
];
