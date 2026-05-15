import { useQuery } from '@tanstack/react-query';
import { Play } from 'lucide-react';
import { useState } from 'react';
import { Link } from 'react-router-dom';
import { getDashboardSummary } from '../api/client';
import { Panel, PanelHeader } from '../components/ui/Panel';
import { PageTitle } from '../components/ui/PageTitle';
import { RadarVisual } from '../components/ui/RadarVisual';

export function DashboardPage() {
  const [checkedTaskIds, setCheckedTaskIds] = useState<string[]>([]);
  const dashboardQuery = useQuery({
    queryKey: ['dashboard-summary'],
    queryFn: getDashboardSummary,
  });
  const summary = dashboardQuery.data;

  return (
    <>
      <PageTitle no="1." title="首页 Dashboard" />
      <div className="dashboard-grid">
        <section className="hello-panel">
          <div>
            <p className="eyebrow">你好，{summary?.greetingName ?? '张三'}</p>
            <h2>今天是你连续学习的第 {summary?.streakDays ?? 0} 天，继续加油。</h2>
            {dashboardQuery.error ? <p className="subtle">Dashboard 数据加载失败，请检查后端服务。</p> : null}
          </div>
          <Link className="primary-btn" to="/interviews">
            <Play size={16} />
            开始训练
          </Link>
        </section>

        <div className="stats-row">
          {(summary?.stats ?? []).map((item) => (
            <article className="stat-card" key={item.title}>
              <p>{item.title}</p>
              <strong>{item.value}</strong>
              <span className={`accent-${item.accent}`}>{item.note}</span>
            </article>
          ))}
        </div>

        <Panel className="wide radar-panel">
          <PanelHeader title="能力雷达图" action="当前能力" />
          <RadarVisual data={summary?.abilityData ?? []} />
        </Panel>

        <section className="side-stack">
          <Panel>
            <PanelHeader title="最近一次训练" />
            <h3>{summary?.latestTraining.title ?? '暂无训练'}</h3>
            <div className="meta-line">
              <span>得分：{summary?.latestTraining.score ?? 0}/100</span>
              <span>用时：{summary?.latestTraining.durationMinutes ?? 0} 分钟</span>
            </div>
            <p className="subtle">时间：{summary?.latestTraining.trainedAt ?? '-'}</p>
            <Link className="secondary-btn" to="/interviews">
              开始新训练
            </Link>
          </Panel>

          <Panel>
            <PanelHeader title="今日学习计划" action="查看全部计划" />
            {(summary?.todayTasks ?? []).map((task) => (
              <label className="check-row" key={task.id}>
                <input
                  type="checkbox"
                  checked={checkedTaskIds.includes(task.id) || task.done}
                  onChange={(event) => {
                    setCheckedTaskIds((prev) => event.target.checked
                      ? [...new Set([...prev, task.id])]
                      : prev.filter((id) => id !== task.id));
                  }}
                />
                <span>{task.title}</span>
                <small>{checkedTaskIds.includes(task.id) || task.done ? '已完成' : task.time}</small>
              </label>
            ))}
          </Panel>
        </section>

        <Panel className="training-row">
          <PanelHeader title="推荐训练" />
          {(summary?.recommendedTrainings ?? []).map((item) => (
            <article className="training-card" key={item.title}>
              <h3>{item.title}</h3>
              <p>难度：{item.difficulty}</p>
              <Link to={item.targetPath}>开始训练</Link>
            </article>
          ))}
        </Panel>
      </div>
    </>
  );
}
