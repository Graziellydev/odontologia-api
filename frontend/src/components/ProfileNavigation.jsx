import { Bell, LogOut, Menu } from 'lucide-react';

export function ProfileSidebar({
  label,
  sections,
  activeKey,
  onSelect,
  isOpen = false,
  onClose,
  info,
  footer = 'Uso acadêmico',
}) {
  return (
    <>
      {isOpen && <button type="button" className="profile-sidebar-backdrop" aria-label="Fechar menu" onClick={onClose} />}
      <aside className={`profile-sidebar${isOpen ? ' is-open' : ''}`} aria-label={`Menu ${label}`}>
        <div className="profile-brand"><strong>UniCatólica</strong><span>Clínica odontológica</span></div>
        <nav className="profile-navigation">
          {sections.map((section) => (
            <div className="profile-nav-section" key={section.label}>
              <p className="profile-nav-caption">{section.label}</p>
              {section.items.map(({ key, label: itemLabel, icon: Icon }) => (
                <button
                  type="button"
                  key={key}
                  className={`profile-nav-item${activeKey === key ? ' is-active' : ''}`}
                  aria-current={activeKey === key ? 'page' : undefined}
                  onClick={() => { onSelect(key); onClose?.(); }}
                >
                  <Icon size={17} strokeWidth={1.8} aria-hidden="true" />
                  <span>{itemLabel}</span>
                </button>
              ))}
            </div>
          ))}
        </nav>
        {info && <div className="profile-sidebar-info"><strong>{info.title}</strong><p>{info.description}</p></div>}
        <div className="profile-sidebar-footer"><strong>UniCatólica</strong><span>{footer}</span></div>
      </aside>
    </>
  );
}

export function ProfileTopbar({
  breadcrumb,
  userName,
  onLogout,
  logoutPending = false,
  logoutLabel,
  onMenuToggle,
}) {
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
