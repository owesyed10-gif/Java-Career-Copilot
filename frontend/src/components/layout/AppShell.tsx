import {
  Bell,
  BookOpen,
  Bot,
  ChevronDown,
  Database,
  FileText,
  FolderSearch,
  Home,
  LogOut,
  Search,
  Settings,
  Settings2,
  UserRound,
} from 'lucide-react';
import { NavLink } from 'react-router-dom';
import { useState, type ReactNode } from 'react';

const navItems = [
  { to: '/', label: '首页', icon: Home },
  { to: '/interviews/create', label: 'AI 面试中心', icon: Bot },
  { to: '/projects/pay/training', label: '项目深挖', icon: FolderSearch },
  { to: '/resumes/upload', label: '简历中心', icon: FileText },
  { to: '/knowledge/retrieval-test', label: '知识库中心', icon: Database },
  { to: '/learning/plan', label: '学习中心', icon: BookOpen },
  { to: '/settings', label: '设置中心', icon: Settings },
];

export function AppShell({
  children,
  userName,
  onLogout,
}: {
  children: ReactNode;
  userName: string;
  onLogout: () => void;
}) {
  const [activeTopPanel, setActiveTopPanel] = useState<'help' | 'notifications' | null>(null);

  return (
    <div className="app">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-mark">
            <Bot size={20} />
          </div>
          <div>
            <strong>Java Career</strong>
            <span>Copilot</span>
          </div>
        </div>

        <nav className="nav-list" aria-label="主导航">
          {navItems.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={`${item.to}-${item.label}`}
                to={item.to}
                end
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
              >
                <Icon size={18} />
                <span>{item.label}</span>
                <ChevronDown size={14} className="nav-chevron" />
              </NavLink>
            );
          })}
        </nav>
      </aside>

      <main className="workspace">
        <header className="topbar">
          <div className="global-search" onClick={() => {
            const input = document.querySelector<HTMLInputElement>('.global-search-input');
            if (input) input.focus();
          }}>
            <Search size={16} />
            <input className="global-search-input" placeholder="搜索页面..." onKeyDown={(e) => {
              if (e.key === 'Enter') {
                const q = (e.target as HTMLInputElement).value.trim();
                if (q) {
                  const navMap: Record<string, string> = {
                    '面试': '/interviews/create', '首页': '/', '项目': '/projects/pay/training',
                    '简历': '/resumes/upload', '知识': '/knowledge/retrieval-test',
                    '学习': '/learning/plan', '设置': '/settings',
                  };
                  for (const [key, path] of Object.entries(navMap)) {
                    if (q.includes(key)) { window.location.href = path; return; }
                  }
                }
              }
            }} />
            <kbd>Ctrl + K</kbd>
          </div>
          <div className="top-actions">
            <button
              type="button"
              className="icon-btn"
              aria-label="帮助"
              onClick={() => setActiveTopPanel(activeTopPanel === 'help' ? null : 'help')}
            >
              <Settings2 size={17} />
            </button>
            <button
              type="button"
              className="icon-btn active-dot"
              aria-label="通知"
              onClick={() => setActiveTopPanel(activeTopPanel === 'notifications' ? null : 'notifications')}
            >
              <Bell size={17} />
            </button>
            <button type="button" className="user-menu" onClick={onLogout}>
              <UserRound size={18} />
              <span>{userName}</span>
              <LogOut size={14} />
            </button>
          </div>
          {activeTopPanel ? (
            <div className="top-popover">
              {activeTopPanel === 'help' ? (
                <>
                  <strong>快捷帮助</strong>
                  <span>从左侧进入面试、知识库、项目深挖和学习计划模块。</span>
                  <span>遇到接口错误时，先确认 8080 后端服务已启动。</span>
                </>
              ) : (
                <>
                  <strong>通知</strong>
                  <span>今日建议完成 1 次专项面试和 1 个学习任务。</span>
                  <span>知识库更新后可在文档列表重新索引。</span>
                </>
              )}
            </div>
          ) : null}
        </header>

        <section className="content-shell">{children}</section>
      </main>
    </div>
  );
}
