import { Navigate, Route, Routes } from 'react-router-dom';
import { useEffect, useState, type ReactNode } from 'react';
import { getCurrentSession, initializeCsrf, logout, type LoginSessionDto } from './api/client';
import { AppShell } from './components/layout/AppShell';
import { DashboardPage } from './pages/DashboardPage';
import { InterviewRoomPage } from './pages/InterviewRoomPage';
import { InterviewCreatePage } from './pages/InterviewCreatePage';
import { InterviewReportPage } from './pages/InterviewReportPage';
import { KnowledgePage } from './pages/KnowledgePage';
import { LearningPlanPage } from './pages/LearningPlanPage';
import { LoginPage } from './pages/LoginPage';
import { ProjectTrainingPage } from './pages/ProjectTrainingPage';
import { ResumeAnalysisPage } from './pages/ResumeAnalysisPage';
import { ResumeUploadPage } from './pages/ResumeUploadPage';
import { SettingsPage } from './pages/SettingsPage';

function RequireAuth({
  session,
  isCheckingSession,
  children,
}: {
  session: LoginSessionDto | null;
  isCheckingSession: boolean;
  children: ReactNode;
}) {
  if (isCheckingSession) return <main className="login-page"><div className="login-card">Loading...</div></main>;
  if (!session) return <Navigate to="/login" replace />;
  return <>{children}</>;
}

export function App() {
  const [session, setSession] = useState<LoginSessionDto | null>(null);
  const [isCheckingSession, setIsCheckingSession] = useState(true);

  useEffect(() => {
    let active = true;
    initializeCsrf()
      .then(() => getCurrentSession())
      .then((nextSession) => {
        if (active) setSession(nextSession);
      })
      .catch(() => {
        if (active) setSession(null);
      })
      .finally(() => {
        if (active) setIsCheckingSession(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleLogin = (nextSession: LoginSessionDto) => {
    setSession(nextSession);
  };

  const handleLogout = async () => {
    try {
      await logout();
    } finally {
      localStorage.removeItem('active-interview-session');
      setSession(null);
    }
  };

  return (
    <Routes>
      <Route
        path="/login"
        element={session ? <Navigate to="/" replace /> : <LoginPage onLogin={handleLogin} />}
      />
      <Route
        path="/*"
        element={
          <RequireAuth session={session} isCheckingSession={isCheckingSession}>
            <AppShell userName={session?.nickname ?? 'User'} onLogout={handleLogout}>
              <Routes>
                <Route path="/" element={<DashboardPage />} />
                <Route path="/interviews" element={<InterviewRoomPage />} />
                <Route path="/interviews/create" element={<InterviewCreatePage />} />
                <Route path="/interviews/:id" element={<InterviewRoomPage />} />
                <Route path="/interviews/:id/report" element={<InterviewReportPage />} />
                <Route path="/resumes/:id/analysis" element={<ResumeAnalysisPage />} />
                <Route path="/resumes/upload" element={<ResumeUploadPage />} />
                <Route path="/projects/:id/training" element={<ProjectTrainingPage />} />
                <Route path="/knowledge/retrieval-test" element={<KnowledgePage />} />
                <Route path="/learning/plan" element={<LearningPlanPage />} />
                <Route path="/settings" element={<SettingsPage />} />
                <Route path="*" element={<Navigate to="/" replace />} />
              </Routes>
            </AppShell>
          </RequireAuth>
        }
      />
    </Routes>
  );
}
