import { CalendarDays, ClipboardList, LayoutDashboard, ListOrdered, MessageCircle, Users } from 'lucide-react';

export const secretariaMenu = [
  {
    label: 'CLÍNICA',
    items: [
      { key: 'visao-geral', label: 'Visão geral', icon: LayoutDashboard, path: '/secretaria/dashboard' },
      { key: 'pacientes', label: 'Pacientes', icon: Users, path: '/secretaria/pacientes' },
      { key: 'fila', label: 'Fila de espera', icon: ListOrdered, path: '/secretaria/fila' },
      { key: 'agenda', label: 'Agenda', icon: CalendarDays, path: '/secretaria/agenda' },
      { key: 'solicitacoes', label: 'Solicitações', icon: ClipboardList, path: '/secretaria/solicitacoes' },
    ],
  },
  {
    label: 'ACOMPANHAMENTO',
    items: [
      { key: 'comunicacao', label: 'Comunicação', icon: MessageCircle, path: '/secretaria/comunicacao' },
    ],
  },
];
