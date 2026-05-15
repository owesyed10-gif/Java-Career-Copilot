import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { completeLearningTask, generateLearningPlan, getLearningPlans } from '../api/client';
import { Panel, PanelHeader } from '../components/ui/Panel';
import { PageTitle } from '../components/ui/PageTitle';
import { useLearningStore } from '../store/learningStore';

export function LearningPlanPage() {
  const [searchParams] = useSearchParams();
  const queryClient = useQueryClient();
  const { completedTaskIds, toggleTask } = useLearningStore();
  const [activeTab, setActiveTab] = useState('我的计划');
  const [activePlanIndex, setActivePlanIndex] = useState(0);
  const [focusedTask, setFocusedTask] = useState('');
  const [sourceReportId, setSourceReportId] = useState(() => {
    return searchParams.get('reportId') ?? '';
  });
  const plansQuery = useQuery({
    queryKey: ['learning-plans'],
    queryFn: getLearningPlans,
  });
  const generateMutation = useMutation({
    mutationFn: () => generateLearningPlan({ reportId: Number(sourceReportId), planType: 'SEVEN_DAYS' }),
    onSuccess: () => {
      setActiveTab('我的计划');
      void queryClient.invalidateQueries({ queryKey: ['learning-plans'] });
    },
  });
  const completeMutation = useMutation({
    mutationFn: ({ planId, taskId }: { planId: number; taskId: string }) => completeLearningTask(planId, taskId),
    onSuccess: (_data, variables) => {
      toggleTask(variables.taskId);
      void queryClient.invalidateQueries({ queryKey: ['learning-plans'] });
    },
  });

  const plan = plansQuery.data?.[activePlanIndex] ?? plansQuery.data?.[0];
  const todayTasks = plan?.days[0]?.tasks ?? [];
  const tabs = ['我的计划', '今日任务', '学习记录', '7 天日历'];
  const canGeneratePlan = Number(sourceReportId) > 0 && !generateMutation.isPending;
  const handleStartLearning = () => {
    setActiveTab('今日任务');
    setFocusedTask(todayTasks[0] ?? '');
  };

  return (
    <>
      <PageTitle no="7." title="学习中心 - 学习计划" />
      <div className="learning-layout">
        <Panel className="plan-tabs">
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
          <div className="plan-list">
            {(plansQuery.data ?? []).map((item, index) => (
              <button
                type="button"
                className={index === activePlanIndex ? 'active' : ''}
                key={item.planId}
                onClick={() => setActivePlanIndex(index)}
              >
                {item.title}
                <small>{index === 0 ? '进行中' : '待开始'}</small>
              </button>
            ))}
            {plansQuery.error ? <p className="subtle">学习计划加载失败。</p> : null}
          </div>
        </Panel>
        <Panel className="calendar-plan">
          <PanelHeader
            title={activeTab === '今日任务' ? '今日任务' : plan?.title ?? '7天提升计划'}
            action={activeTab === '学习记录' ? '最近完成' : '目标：提升 JVM 和并发薄弱能力'}
          />
          {activeTab === '我的计划' || activeTab === '7 天日历' ? (
            (plan?.days ?? []).map((day, index) => (
              <article className={index === 0 ? 'active' : ''} key={day.day}>
                <span>第 {day.day} 天</span>
                <strong>{day.topic}</strong>
                <small>{day.status === 'TODO' ? '进行中' : day.status}</small>
              </article>
            ))
          ) : null}
          {activeTab === '今日任务' ? (
            todayTasks.map((task) => (
              <article className={focusedTask === task ? 'active' : ''} key={task}>
                <span>今日</span>
                <strong>{task}</strong>
                <small>{completedTaskIds.includes(task) ? '已完成' : '待完成'}</small>
              </article>
            ))
          ) : null}
          {activeTab === '学习记录' ? (
            completedTaskIds.length ? (
              completedTaskIds.map((task) => (
                <article key={task}>
                  <span>完成</span>
                  <strong>{task}</strong>
                  <small>已完成</small>
                </article>
              ))
            ) : (
              <p className="subtle">暂无学习记录。</p>
            )
          ) : null}
        </Panel>
        <Panel className="today-task">
          <PanelHeader title={`今日任务（${completedTaskIds.length}/${todayTasks.length || 1}）`} />
          <label className="source-report-row">
            来源面试报告 ID
            <input
              type="number"
              min={1}
              value={sourceReportId}
              placeholder="完成面试后自动带入"
              onChange={(event) => setSourceReportId(event.target.value)}
            />
          </label>
          {generateMutation.error ? <p className="subtle">学习计划生成失败，请检查后端日志后重试。</p> : null}
          {todayTasks.map((task) => {
            const checked = completedTaskIds.includes(task);
            return (
              <label className="check-row" key={task}>
                <input
                  type="checkbox"
                  checked={checked}
                  onChange={() => plan && completeMutation.mutate({ planId: plan.planId, taskId: task })}
                />
                <span>{task}</span>
                <small>{checked ? '已完成' : '20 min'}</small>
              </label>
            );
          })}
          <button type="button" className="primary-btn" onClick={handleStartLearning} disabled={!todayTasks.length}>
            开始学习
          </button>
          <button
            type="button"
            className="ghost-btn"
            onClick={() => generateMutation.mutate()}
            disabled={!canGeneratePlan}
          >
            {generateMutation.isPending ? '生成中' : '生成学习计划'}
          </button>
        </Panel>
      </div>
    </>
  );
}
