import { GraduationCap, LayoutDashboard, Star } from 'lucide-react';

export const coordenadorMenu = [
  {
    label: 'COORDENAÇÃO',
    items: [
      { key: 'metricas', label: 'Painel de métricas', icon: LayoutDashboard, path: '/coordenador/metricas' },
      { key: 'desempenho', label: 'Desempenho acadêmico', icon: GraduationCap, path: '/coordenador/desempenho' },
      { key: 'satisfacao', label: 'Avaliações de satisfação', icon: Star, path: '/coordenador/satisfacao' },
    ],
  },
];
