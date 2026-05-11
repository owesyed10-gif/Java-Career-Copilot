import { useQuery } from '@tanstack/react-query';
import { Bot, Download, RefreshCw, ShieldCheck } from 'lucide-react';
import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { analyzeResume } from '../api/client';
import { Panel, PanelHeader } from '../components/ui/Panel';
import { PageTitle } from '../components/ui/PageTitle';

export function ResumeAnalysisPage() {
  const { id } = useParams<{ id: string }>();
  const [activeTab, setActiveTab] = useState('项目经历');
  const [activeProjectIndex, setActiveProjectIndex] = useState(0);
  const resumeId = Number(id) || 0;
  const resumeQuery = useQuery({
    queryKey: ['resume-analysis', resumeId],
    queryFn: () => analyzeResume(resumeId),
    enabled: resumeId > 0,
  });
  const resume = resumeQuery.data;
  const project = resume?.projects[activeProjectIndex] ?? resume?.projects[0];
  const tabs = ['基本信息', '技术栈', '项目经历', '风险分析', '亮点总结', '推荐问题'];

  const handleDownload = () => {
    if (!resume) return;
    const blob = new Blob([JSON.stringify(resume, null, 2)], { type: 'application/json;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = `resume-analysis-${resumeId}.json`;
    anchor.click();
    URL.revokeObjectURL(url);
  };

  return (
    <>
      <PageTitle no="4." title="简历中心 - 解析结果" />
      <div className="resume-layout">
        <Panel className="resume-main">
          <div className="report-toolbar">
            <div className="resume-owner">
              <div className="avatar-bot">
                <Bot size={22} />
              </div>
              <div>
                <h2>张三的简历</h2>
                <p>{resume?.status === 'PARSED' ? '解析完成' : '正在解析'}</p>
                {resumeQuery.error ? <p className="subtle">简历解析加载失败，请检查后端服务。</p> : null}
              </div>
            </div>
            <div className="button-row">
              <button type="button" className="ghost-btn" onClick={() => resumeQuery.refetch()}>
                <RefreshCw size={16} />
                重新解析
              </button>
              <button type="button" className="ghost-btn" onClick={handleDownload} disabled={!resume}>
                <Download size={16} />
                下载解析结果
              </button>
            </div>
          </div>

          <div className="tabs">
            {tabs.map((tab) => (
              <button
                type="button"
                className={activeTab === tab ? 'active' : ''}
                key={tab}
                onClick={() => setActiveTab(tab)}
              >
                {tab}
              </button>
            ))}
          </div>

          <div className="resume-body">
            <aside>
              {(resume?.projects ?? []).map((item, index) => (
                <button
                  type="button"
                  key={item.id}
                  className={index === activeProjectIndex ? 'active' : ''}
                  onClick={() => {
                    setActiveProjectIndex(index);
                    setActiveTab('项目经历');
                  }}
                >
                  {item.name}
                </button>
              ))}
            </aside>
            <article>
              {activeTab === '基本信息' ? (
                <>
                  <h3>候选人画像 <span>{resume?.profile.targetRole ?? 'Java后端研发工程师'}</span></h3>
                  <p>工作年限：{resume?.profile.experienceYears ?? 0} 年。系统会结合简历项目、技能栈和风险点生成后续训练内容。</p>
                </>
              ) : null}
              {activeTab === '技术栈' ? (
                <>
                  <h3>技术栈 <span>{resume?.profile.targetRole ?? 'Java后端研发工程师'}</span></h3>
                  <div className="tag-row">
                    {(resume?.profile.skills ?? []).map((skill) => (
                      <span key={skill}>{skill}</span>
                    ))}
                  </div>
                </>
              ) : null}
              {activeTab === '项目经历' ? (
                <>
                  <h3>
                    {project?.name ?? '支付系统'} <span>{resume?.profile.targetRole ?? 'Java后端研发工程师'}</span>
                  </h3>
                  <p>系统根据简历解析出技术栈、项目关键词、风险点和可能被深挖的问题，供后续面试 Agent 使用。</p>
                  <div className="project-detail-grid">
                    <div>
                      <h4>项目关键词</h4>
                      <ol>
                        {(project?.keywords ?? []).map((keyword) => (
                          <li key={keyword}>{keyword}</li>
                        ))}
                      </ol>
                    </div>
                    <div className="system-box">
                      <ShieldCheck size={34} />
                      <strong>系统风险识别</strong>
                      <p>{project?.riskPoints[0] ?? '等待风险点生成。'}</p>
                    </div>
                  </div>
                </>
              ) : null}
              {activeTab === '风险分析' ? (
                <div>
                  <h3>风险分析 <span>{project?.name ?? '项目'}</span></h3>
                  <ol>
                    {(project?.riskPoints ?? []).map((risk) => (
                      <li key={risk}>{risk}</li>
                    ))}
                  </ol>
                </div>
              ) : null}
              {activeTab === '亮点总结' ? (
                <div>
                  <h3>亮点总结 <span>{project?.name ?? '项目'}</span></h3>
                  <p>可围绕核心技术栈、业务复杂度、稳定性治理和性能优化展开表达。</p>
                </div>
              ) : null}
              {activeTab === '推荐问题' ? (
                <div>
                  <h3>推荐问题 <span>{project?.name ?? '项目'}</span></h3>
                  <ol>
                    {(project?.deepDiveQuestions ?? []).map((question) => (
                      <li key={question}>{question}</li>
                    ))}
                  </ol>
                </div>
              ) : null}
            </article>
          </div>
        </Panel>
        <Panel className="deep-questions">
          <PanelHeader title="可能被问到的问题" action="查看更多" />
          {(project?.deepDiveQuestions ?? []).map((question, index) => (
            <Link
              key={question}
              to={`/interviews/create?resumeId=${resumeId}&interviewType=PROJECT_DEEP_DIVE`}
            >
              {index + 1}. {question}
            </Link>
          ))}
        </Panel>
      </div>
    </>
  );
}
