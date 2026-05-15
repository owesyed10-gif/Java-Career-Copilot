import { useMutation } from '@tanstack/react-query';
import { Bot, Play } from 'lucide-react';
import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { createInterviewSession } from '../api/client';
import { Panel, PanelHeader } from '../components/ui/Panel';
import { PageTitle } from '../components/ui/PageTitle';

export function InterviewCreatePage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const resumeId = Number(searchParams.get('resumeId')) || undefined;
  const initialInterviewType = searchParams.get('interviewType') ?? (resumeId ? 'PROJECT_DEEP_DIVE' : 'JAVA_BASIC');
  const [interviewType, setInterviewType] = useState(initialInterviewType);
  const [difficulty, setDifficulty] = useState('MIDDLE');
  const [maxQuestionCount, setMaxQuestionCount] = useState(5);
  const createMutation = useMutation({
    mutationFn: () => createInterviewSession({
      interviewType,
      difficulty,
      maxQuestionCount,
      resumeId,
      useResume: Boolean(resumeId),
    }),
    onSuccess: (data) => {
      localStorage.setItem('active-interview-session', String(data.sessionId));
      navigate(`/interviews/${data.sessionId}`);
    },
  });

  return (
    <>
      <PageTitle no="2." title="AI 面试中心 - 创建面试" />
      <div className="knowledge-layout">
        <Panel className="resume-main">
          <PanelHeader title="面试参数" />
          <label className="source-report-row">
            面试方向
            <select value={interviewType} onChange={(event) => setInterviewType(event.target.value)}>
              <option value="JAVA_BASIC">Java 基础</option>
              <option value="JVM">JVM</option>
              <option value="REDIS">Redis</option>
              <option value="MYSQL">MySQL</option>
              <option value="PROJECT_DEEP_DIVE">项目深挖</option>
            </select>
          </label>
          {resumeId ? <p className="subtle">将结合简历 #{resumeId} 的项目经历生成第一题。</p> : null}
          <label className="source-report-row">
            难度
            <select value={difficulty} onChange={(event) => setDifficulty(event.target.value)}>
              <option value="EASY">初级</option>
              <option value="MIDDLE">中级</option>
              <option value="HARD">高级</option>
            </select>
          </label>
          <label className="source-report-row">
            主问题数量
            <input
              type="number"
              min={1}
              max={20}
              value={maxQuestionCount}
              onChange={(event) => setMaxQuestionCount(Number(event.target.value))}
            />
          </label>
          {createMutation.error ? <p className="subtle">创建失败，请检查后端配置。</p> : null}
          <button
            type="button"
            className="primary-btn"
            disabled={createMutation.isPending}
            onClick={() => createMutation.mutate()}
          >
            <Play size={16} />
            {createMutation.isPending ? '正在生成第一题' : '开始面试'}
          </button>
        </Panel>
        <Panel>
          <Bot size={28} />
          <h3>动态追问面试</h3>
          <p className="subtle">问题会结合知识库召回内容生成，追问不占用主问题数量。</p>
        </Panel>
      </div>
    </>
  );
}
