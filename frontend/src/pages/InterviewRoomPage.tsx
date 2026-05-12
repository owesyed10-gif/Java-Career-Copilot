import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Plus, Send, X } from 'lucide-react';
import { useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { useState, useEffect, useCallback } from 'react';
import { createInterviewSession, getInterview, getLatestEvaluation, finishInterview } from '../api/client';
import { Panel, PanelHeader } from '../components/ui/Panel';
import { PageTitle } from '../components/ui/PageTitle';
import { PointGroup } from '../components/ui/PointGroup';
import { useInterviewStore, getAgentStateLabel } from '../store/interviewStore';
import { useInterviewSSE } from '../hooks/useInterviewSSE';
import { useTypewriter } from '../hooks/useTypewriter';

const DEFAULT_TYPE = 'JAVA_BASIC';
const DEFAULT_DIFFICULTY = 'MIDDLE';

const interviewTypes = [
  { label: 'Java 基础', value: 'JAVA_BASIC' },
  { label: 'JVM', value: 'JVM' },
  { label: 'Redis', value: 'REDIS' },
  { label: 'MySQL', value: 'MYSQL' },
];

export function InterviewRoomPage() {
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const { id: paramId } = useParams<{ id: string }>();
  const [searchParams] = useSearchParams();
  const { answer, setAnswer } = useInterviewStore();
  const resetStream = useInterviewStore((s) => s.resetStream);

  // Read project context from URL for scenario-specific interviews
  const urlProject = searchParams.get('project') || '';
  const urlDimension = searchParams.get('dimension') || '';

  const [sessionId, setSessionId] = useState<number>(() => {
    if (paramId) {
      const num = Number(paramId);
      if (!Number.isNaN(num) && num > 0) {
        localStorage.setItem('active-interview-session', String(num));
        return num;
      }
    }
    const stored = localStorage.getItem('active-interview-session');
    return stored ? Number(stored) : 0;
  });
  const [interviewType, setInterviewType] = useState(
    urlProject ? 'PROJECT' : DEFAULT_TYPE
  );
  const [difficulty, setDifficulty] = useState(DEFAULT_DIFFICULTY);
  const [showCreate, setShowCreate] = useState(false);
  const [activeMessageId, setActiveMessageId] = useState<number | null>(null);
  const [sendError, setSendError] = useState<string | null>(null);
  const [evaluationReady, setEvaluationReady] = useState(false);

  useEffect(() => {
    if (!paramId) return;
    const routeSessionId = Number(paramId);
    if (!Number.isNaN(routeSessionId) && routeSessionId > 0 && routeSessionId !== sessionId) {
      localStorage.setItem('active-interview-session', String(routeSessionId));
      setSessionId(routeSessionId);
    }
  }, [paramId, sessionId]);

  // Build interview type options, adding project context when available
  const availableTypes = urlProject
    ? [
        { label: `项目深挖：${urlDimension || urlProject}`, value: 'JAVA_BASIC' },
        ...interviewTypes.filter(t => t.value !== 'JAVA_BASIC'),
      ]
    : interviewTypes;

  // Streaming state from store
  const streamStatus = useInterviewStore((s) => s.streamStatus);
  const streamingMessageContent = useInterviewStore((s) => s.streamingMessageContent);
  const streamingMessageId = useInterviewStore((s) => s.streamingMessageId);
  const liveEvaluation = useInterviewStore((s) => s.liveEvaluation);
  const agentState = useInterviewStore((s) => s.agentState);
  const citations = useInterviewStore((s) => s.citations);
  const streamError = useInterviewStore((s) => s.streamError);

  // SSE hooks
  const { startStreaming, cancelStreaming } = useInterviewSSE(sessionId);
  const { visibleText: typewriterText, isAnimating: isTypewriting } = useTypewriter(
    streamingMessageContent,
    streamStatus === 'streaming',
    { resetKey: streamingMessageId ?? undefined },
  );

  const sessionQuery = useQuery({
    queryKey: ['interview', sessionId],
    queryFn: () => getInterview(sessionId),
    enabled: sessionId > 0,
    retry: false,
    staleTime: 5000,
  });

  // Reset streaming state when switching to a different interview session
  useEffect(() => {
    resetStream();
  }, [sessionId, resetStream]);

  useEffect(() => {
    if (sessionQuery.isError && sessionId > 0) {
      localStorage.removeItem('active-interview-session');
      setSessionId(0);
    }
  }, [sessionQuery.isError, sessionId]);

  useEffect(() => {
    if (sessionQuery.data?.messages?.some((message) => message.role === 'user')) {
      setEvaluationReady(true);
    }
  }, [sessionQuery.data?.messages]);

  // One-time evaluation fetch (no polling — SSE handles live updates)
  const evaluationQuery = useQuery({
    queryKey: ['interview-evaluation', sessionId],
    queryFn: () => getLatestEvaluation(sessionId),
    enabled: sessionId > 0 && evaluationReady,
    retry: false,
  });

  const createMutation = useMutation({
    mutationFn: () => createInterviewSession({ interviewType, difficulty, maxQuestionCount: 5 }),
    onSuccess: (data) => {
      const id = data.sessionId;
      localStorage.setItem('active-interview-session', String(id));
      setSessionId(id);
      setShowCreate(false);
      navigate(`/interviews/${id}`, { replace: true });
      void queryClient.invalidateQueries({ queryKey: ['interview', id] });
    },
  });

  const finishMutation = useMutation({
    mutationFn: () => finishInterview(sessionId),
    onSuccess: (data) => {
      localStorage.removeItem('active-interview-session');
      void queryClient.invalidateQueries({ queryKey: ['interview-evaluation', sessionId] });
      navigate(`/interviews/${data.sessionId}/report`);
    },
  });

  const handleSend = useCallback(async () => {
    const trimmed = answer.trim();
    if (!trimmed) return;
    if (streamStatus === 'streaming' || streamStatus === 'connecting') return;

    const currentQuestion = [...messages]
      .reverse()
      .find((m) => m.role === 'assistant');
    if (!currentQuestion) return;

    setSendError(null);
    setAnswer('');

    try {
      await startStreaming(trimmed, currentQuestion.id);
      setEvaluationReady(true);
      // After streaming completes, refetch to get persisted messages and eval
      void queryClient.invalidateQueries({ queryKey: ['interview', sessionId] });
      void queryClient.invalidateQueries({ queryKey: ['interview-evaluation', sessionId] });
    } catch (e) {
      setSendError(e instanceof Error ? e.message : '发送失败，请重试');
    }
  }, [answer, streamStatus, setAnswer, startStreaming, sessionId, queryClient]);

  const handleCancel = useCallback(() => {
    cancelStreaming();
  }, [cancelStreaming]);

  const messages = sessionQuery.data?.messages ?? [];
  const assistantMessages = messages.filter((m) => m.role === 'assistant');
  const displayEval = liveEvaluation ?? evaluationQuery.data;

  const isStreamingActive = streamStatus === 'streaming' || streamStatus === 'connecting';

  const handleNewInterview = () => {
    cancelStreaming();
    setSessionId(0);
    setEvaluationReady(false);
    localStorage.removeItem('active-interview-session');
    setShowCreate(true);
    navigate('/interviews', { replace: true });
  };

  if (!sessionId || showCreate) {
    return (
      <>
        <PageTitle no="2." title="创建面试" />
        <div className="create-page">
          <div className="create-card">
            <h2>开始新面试</h2>
            <div className="form-row">
              <label>面试方向</label>
              <select value={interviewType} onChange={(e) => setInterviewType(e.target.value)}>
                {availableTypes.map((t) => (
                  <option key={t.value} value={t.value}>{t.label}</option>
                ))}
              </select>
            </div>
            <div className="form-row">
              <label>难度</label>
              <select value={difficulty} onChange={(e) => setDifficulty(e.target.value)}>
                <option value="EASY">简单</option>
                <option value="MIDDLE">中等</option>
                <option value="HARD">困难</option>
              </select>
            </div>
            <button
              className="primary-btn"
              onClick={() => createMutation.mutate()}
              disabled={createMutation.isPending}
            >
              {createMutation.isPending ? '创建中...' : '开始面试'}
            </button>
            {createMutation.error ? <p className="subtle">创建失败，请检查后端服务。</p> : null}
          </div>
        </div>
      </>
    );
  }

  return (
    <>
      <PageTitle no="2." title="AI 面试进行中" />
      <div className="interview-layout">
        <Panel className="interview-header">
          <div>
            <span className="eyebrow">面试主题</span>
            <h2>{sessionQuery.data?.title ?? '面试进行中'}</h2>
          </div>
          <div className="timer">
            <button className="ghost-btn" onClick={handleNewInterview}>
              <Plus size={16} /> 新建
            </button>
            {sessionId > 0 ? (
              <button
                type="button"
                className="danger-btn"
                onClick={() => finishMutation.mutate()}
                disabled={finishMutation.isPending || isStreamingActive}
              >
                {finishMutation.isPending ? '生成报告中...' : '结束面试'}
              </button>
            ) : null}
          </div>
          {finishMutation.error ? <p className="subtle">报告生成失败，请稍后重试。</p> : null}
        </Panel>

        <Panel className="question-list">
          <PanelHeader title="消息记录" />
          {assistantMessages.map((m, i) => (
            <button
              type="button"
              key={m.id}
              className={`question-item ${activeMessageId === m.id || (!activeMessageId && i === assistantMessages.length - 1) ? 'active' : ''}`}
              onClick={() => setActiveMessageId(m.id)}
            >
              <span>{i + 1}.</span>
              {m.content.slice(0, 20)}{m.content.length > 20 ? '...' : ''}
            </button>
          ))}
        </Panel>

        <Panel className="chat-panel">
          <div className="chat-scroll">
            {sessionQuery.error ? <p className="subtle">面试会话加载失败，请检查后端服务。</p> : null}

            {messages.map((message) => (
              <article className={`message ${message.role === 'assistant' ? 'ai' : 'me'}`} key={message.id}>
                <div className="message-head">
                  <strong>{message.role === 'assistant' ? 'AI 面试官' : '我的回答'}</strong>
                  <span>{message.createdAt?.slice(11, 19) ?? ''}</span>
                </div>
                <p>{message.content}</p>
              </article>
            ))}

            {/* Streaming placeholder during connection */}
            {streamStatus === 'connecting' && (
              <article className="message ai streaming">
                <div className="message-head">
                  <strong>AI 面试官</strong>
                  <span>连接中</span>
                </div>
                <p>正在建立实时连接...</p>
              </article>
            )}

            {/* Live streaming message */}
            {streamStatus === 'streaming' && (
              <article className="message ai streaming">
                <div className="message-head">
                  <strong>AI 面试官</strong>
                  <span className="agent-state-badge">{getAgentStateLabel(agentState)}</span>
                </div>
                <p>
                  {typewriterText || '...'}
                  {isTypewriting && <span className="typewriter-cursor">|</span>}
                </p>
                {citations.length > 0 && (
                  <div className="citations-bar">
                    <span>参考来源:</span>
                    {citations.map((c, i) => (
                      <span key={i} className="citation-chip">{c.titlePath}</span>
                    ))}
                  </div>
                )}
              </article>
            )}

            {/* Stream error */}
            {streamStatus === 'error' && streamError && (
              <article className="message ai error">
                <div className="message-head">
                  <strong>AI 面试官</strong>
                  <span>错误</span>
                </div>
                <p>{streamError}</p>
              </article>
            )}
          </div>

          <div className="answer-bar">
            <input
              value={answer}
              onChange={(e) => setAnswer(e.target.value)}
              onKeyDown={(e) => { if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); handleSend(); } }}
              placeholder="请输入你的回答...（Enter 发送）"
              disabled={isStreamingActive}
            />
            {isStreamingActive && (
              <button type="button" className="ghost-btn" onClick={handleCancel}>
                <X size={16} /> 取消
              </button>
            )}
            <button
              type="button"
              className="primary-btn"
              onClick={handleSend}
              disabled={isStreamingActive || !answer.trim() || !messages.some((m) => m.role === 'assistant')}
            >
              <Send size={16} />
              发送
            </button>
          </div>
          {sendError && <p className="subtle">{sendError}</p>}
        </Panel>

        <Panel className="analysis-panel">
          <PanelHeader title="实时分析" />
          <div className="score-ring">
            <strong>{displayEval?.score ?? 0}</strong>
            <span>/100</span>
            <small>得分</small>
          </div>
          <PointGroup title="命中知识点" tone="good" items={displayEval?.hitPoints ?? []} />
          <PointGroup title="待补充知识点" tone="warn" items={displayEval?.missingPoints ?? []} />
          <div className="suggest-box">
            <strong>追问/建议</strong>
            <p>{displayEval?.followUpQuestion ?? displayEval?.suggestion ?? '等待评估结果...'}</p>
          </div>
        </Panel>
      </div>
    </>
  );
}
