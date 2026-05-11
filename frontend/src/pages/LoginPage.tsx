import { FormEvent, useEffect, useState } from 'react';
import { Bot, LogIn, Mail } from 'lucide-react';
import { login, requestEmailCode, type LoginSessionDto } from '../api/client';

interface LoginPageProps {
  onLogin: (session: LoginSessionDto) => void;
}

export function LoginPage({ onLogin }: LoginPageProps) {
  const [email, setEmail] = useState('');
  const [code, setCode] = useState('');
  const [cooldown, setCooldown] = useState(0);
  const [isSendingCode, setIsSendingCode] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  useEffect(() => {
    if (cooldown <= 0) return undefined;
    const timer = window.setInterval(() => {
      setCooldown((current) => Math.max(0, current - 1));
    }, 1000);
    return () => window.clearInterval(timer);
  }, [cooldown]);

  const handleSendCode = async () => {
    const normalizedEmail = email.trim();
    if (!normalizedEmail || cooldown > 0) return;
    setIsSendingCode(true);
    setError('');
    setNotice('');
    try {
      const result = await requestEmailCode({ email: normalizedEmail });
      setCooldown(result.cooldownSeconds);
      if (result.debugCode) {
        setCode(result.debugCode);
        setNotice(`Development verification code: ${result.debugCode}`);
      } else {
        setNotice('Verification code sent. Check your email.');
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to send verification code.');
    } finally {
      setIsSendingCode(false);
    }
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setIsSubmitting(true);
    setError('');
    try {
      const session = await login({ email: email.trim(), code: code.trim() });
      onLogin(session);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Sign in failed. Please try again.');
    } finally {
      setIsSubmitting(false);
    }
  };

  const isSubmitDisabled = isSubmitting || !email.trim() || !/^\d{6}$/.test(code.trim());
  const isSendDisabled = isSendingCode || !email.trim() || cooldown > 0;

  return (
    <main className="login-page">
      <form className="login-card" onSubmit={handleSubmit}>
        <div className="login-brand">
          <div className="brand-mark">
            <Bot size={22} />
          </div>
          <div>
            <strong>Java Career</strong>
            <span>Copilot</span>
          </div>
        </div>
        <div>
          <h1>Sign in</h1>
          <p>Use your email verification code to continue.</p>
        </div>
        <label>
          Email
          <input
            type="email"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            autoComplete="email"
            placeholder="you@example.com"
          />
        </label>
        <label>
          Verification code
          <div className="code-row">
            <input
              inputMode="numeric"
              maxLength={6}
              value={code}
              onChange={(event) => setCode(event.target.value.replace(/\D/g, '').slice(0, 6))}
              autoComplete="one-time-code"
              placeholder="6-digit code"
            />
            <button type="button" className="ghost-btn" onClick={handleSendCode} disabled={isSendDisabled}>
              <Mail size={15} />
              {cooldown > 0 ? `${cooldown}s` : isSendingCode ? 'Sending' : 'Send'}
            </button>
          </div>
        </label>
        {notice ? <p className="login-notice">{notice}</p> : null}
        {error ? <p className="login-error">{error}</p> : null}
        <button type="submit" className="primary-btn" disabled={isSubmitDisabled}>
          <LogIn size={16} />
          {isSubmitting ? 'Signing in...' : 'Sign in'}
        </button>
      </form>
    </main>
  );
}
