import { useQuery } from '@tanstack/react-query';
import { FileDown, Share2 } from 'lucide-react';
import { Link, useParams } from 'react-router-dom';
import { getInterviewReport } from '../api/client';
import { Panel, PanelHeader } from '../components/ui/Panel';
import { PageTitle } from '../components/ui/PageTitle';
import { PointGroup } from '../components/ui/PointGroup';
import { ProgressRow } from '../components/ui/ProgressRow';
import { RadarVisual } from '../components/ui/RadarVisual';
import { useReportSSE } from '../hooks/useReportSSE';
import { useInterviewStore, getAgentStateLabel } from '../store/interviewStore';

export function InterviewReportPage() {
  const { id } = useParams<{ id: string }>();
  const sessionId = Number(id) || 0;

  const { isStreaming } = useReportSSE(sessionId);
  const reportSections = useInterviewStore((s) => s.reportSections);
  const agentState = useInterviewStore((s) => s.agentState);

  const reportQuery = useQuery({
    queryKey: ['interview-report', sessionId],
    queryFn: () => getInterviewReport(sessionId),
    enabled: sessionId > 0 && !isStreaming,
    retry: false,
  });
  const report = reportQuery.data;

  const scoreRows = Object.entries(
    report?.moduleScores ?? (reportSections.module ? { 综合: 0 } : {
      Java基础: 0,
      Redis: 0,
      JVM: 0,
    })
  );
  const radarData = scoreRows.map(([subject, score]) => ({
    subject,
    score,
    last: Math.max(0, score - 8),
  }));
  const reportTitle = sessionId > 0 ? `面试报告 #${sessionId}` : '面试报告';
  const starCount = Math.max(1, Math.min(5, Math.round((report?.totalScore ?? 0) / 20)));
  const stars = '★★★★★'.slice(0, starCount) + '☆☆☆☆☆'.slice(0, 5 - starCount);

  const handleDownload = () => {
    if (!report) return;
    const blob = new Blob([JSON.stringify(report, null, 2)], { type: 'application/json;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = `interview-report-${sessionId}.json`;
    anchor.click();
    URL.revokeObjectURL(url);
  };

  const handleShare = async () => {
    const shareText = `${reportTitle}：综合得分 ${report?.totalScore ?? 0}/100`;
    if (navigator.share) {
      await navigator.share({ title: reportTitle, text: shareText, url: window.location.href });
      return;
    }
    await navigator.clipboard.writeText(`${shareText} ${window.location.href}`);
  };

  if (reportQuery.isError && !isStreaming) {
    return (
      <>
        <PageTitle no="3." title="面试报告" />
        <Panel className="error-state">
          <span className="eyebrow">报告加载失败</span>
          <h2>当前面试报告还没有生成成功</h2>
          <p>请先确认后端面试结束接口已成功生成报告，然后再进入报告页查看结果。</p>
          <div className="button-row">
            <button type="button" className="ghost-btn" onClick={() => reportQuery.refetch()}>
              重新加载
            </button>
            <Link className="primary-btn" to="/interviews">
              返回面试中心
            </Link>
          </div>
        </Panel>
      </>
    );
  }

  return (
    <>
      <PageTitle no="3." title="面试报告" />

      {/* Streaming indicator */}
      {isStreaming && (
        <div className="streaming-indicator">
          {getAgentStateLabel(agentState)}
        </div>
      )}

      <div className="report-grid">
        <Panel className="report-summary">
          <div className="report-toolbar">
            <div>
              <span className="eyebrow">面试报告</span>
              <h2>{reportTitle}</h2>
              <p>训练时间：报告生成后可下载归档</p>
              {reportQuery.error ? <p className="subtle">报告加载失败，请检查后端服务。</p> : null}
            </div>
            <div className="button-row">
              <button type="button" className="ghost-btn" onClick={handleDownload} disabled={!report}>
                <FileDown size={16} />
                下载报告
              </button>
              <button type="button" className="ghost-btn" onClick={handleShare} disabled={!report}>
                <Share2 size={16} />
                分享报告
              </button>
            </div>
          </div>
        </Panel>

        <Panel className="score-card">
          <p>综合得分</p>
          <strong>{report?.totalScore ?? 0}</strong>
          <span>/100</span>
          <small>中等偏上</small>
        </Panel>
        <Panel className="report-radar">
          <RadarVisual compact data={radarData} />
        </Panel>
        <Panel className="expression">
          <PanelHeader title="表现评估" />
          <p>{report?.summary ?? reportSections.summary ?? '正在加载报告总结...'}</p>
          <div className="stars">{stars}</div>
        </Panel>
        <Panel className="knowledge-bars">
          <PanelHeader title="知识点得分" />
          {scoreRows.map(([label, value]) => (
            <ProgressRow key={label} label={label} value={value} />
          ))}
        </Panel>
        <Panel>
          <PointGroup title="优势知识点" tone="good" items={scoreRows.filter(([, value]) => value >= 70).map(([label]) => label)} />
        </Panel>
        <Panel>
          <PointGroup title="待提升知识点" tone="bad" items={report?.weaknessPoints ?? []} />
        </Panel>
        <Panel className="learning-suggestion">
          <PanelHeader title="学习建议" />
          <ol>
            {(report?.questionReviews ?? []).map((review) => (
              <li key={review.question}>{review.suggestion}</li>
            ))}
            {report?.questionReviews.length ? null : <li>正在加载学习建议...</li>}
          </ol>
          <Link
            className="primary-btn"
            to={report ? `/learning/plan?reportId=${report.reportId}` : '/learning/plan'}
          >
            生成学习计划
          </Link>
        </Panel>
      </div>
    </>
  );
}
