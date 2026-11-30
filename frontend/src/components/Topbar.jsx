import { Bell, LogOut, Menu } from 'lucide-react';
import './ProfileNavigation.css';

const nomesPerfis = {
  secretaria: 'Secretaria',
  aluno: 'Aluno',
  coordenador: 'Coordenador',
};
const nomesPaginasAdicionais = { agendamentos: 'Agendamentos' };

export default function Topbar({
  profile,
  navigation,
  activeKey,
  detail,
  userName,
  onLogout,
  logoutPending = false,
  logoutLabel,
  onMenuToggle,
}) {
  const page = navigation.flatMap((section) => section.items).find((item) => item.key === activeKey);
  const breadcrumb = ['Clínica acadêmica', nomesPerfis[profile], page?.label || nomesPaginasAdicionais[activeKey], detail].filter(Boolean).join(' / ');
  const initial = userName?.trim()?.[0]?.toLocaleUpperCase('pt-BR') || '?';
  const currentDate = new Date().toLocaleDateString('pt-BR', {
    day: '2-digit', month: 'short', year: 'numeric',
  });

  return (
    <header className="profile-topbar">
      <div className="profile-topbar-leading">
        <button type="button" className="profile-menu-toggle" onClick={onMenuToggle} aria-label="Abrir menu lateral">
          <Menu size={19} aria-hidden="true" />
        </button>
        <span className="profile-breadcrumb">{breadcrumb}</span>
      </div>
      <div className="profile-topbar-actions">
        <Bell className="profile-notification-icon" size={17} strokeWidth={1.8} aria-hidden="true" />
        <span className="profile-current-date">{currentDate}</span>
        <div className="profile-user" title={userName || ''}>
          <span className="profile-avatar" aria-hidden="true">{initial}</span>
          <strong>{userName || 'Usuário'}</strong>
        </div>
        <button type="button" className="profile-logout" onClick={onLogout} disabled={logoutPending}>
          <LogOut size={15} aria-hidden="true" />
          <span>{logoutLabel || (logoutPending ? 'Saindo...' : 'Sair')}</span>
        </button>
      </div>
    </header>
  );
}
