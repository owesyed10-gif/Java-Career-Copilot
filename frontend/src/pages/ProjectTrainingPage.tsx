import { useQuery } from '@tanstack/react-query';
import { ChevronDown, Plus } from 'lucide-react';
import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { getProjectTraining } from '../api/client';
import { Panel, PanelHeader } from '../components/ui/Panel';
import { PageTitle } from '../components/ui/PageTitle';

const dimensionContent: Record<string, { questions: string[]; knowledgeCards: string[] }> = {
  业务流程: {
    questions: [
      '支付主流程从下单到回调完成有哪些关键状态？',
      '订单、支付单、账务流水之间如何建模？',
      '支付成功但业务回写失败时如何处理？',
      '退款和支付流程有哪些共用边界？',
    ],
    knowledgeCards: ['支付单模型', '状态流转', '回调处理', '账务流水'],
  },
  幂等设计: {
    questions: [
      '你是如何设计支付幂等性的？',
      '事务补偿可以从哪些维度来兜底？',
      '如果用户重复点击支付，如何处理？',
      '支付回调重复通知，如何保证幂等？',
      '如何评估哪笔支付失败了？为什么会失败？',
    ],
    knowledgeCards: ['幂等概念', '唯一索引方案', '分布式锁方案', 'Token 方案', '状态机方案'],
  },
  状态机设计: {
    questions: [
      '支付单状态机有哪些状态，哪些状态不可逆？',
      '如何防止非法状态流转？',
      '状态机和幂等校验应该如何配合？',
      '超时关闭和支付成功并发发生时如何裁决？',
    ],
    knowledgeCards: ['状态机', '状态流转表', 'CAS 更新', '并发裁决'],
  },
  消息可靠性: {
    questions: [
      '支付成功消息如何保证不丢？',
      '本地事务和消息发送之间如何保持一致？',
      '消费者重复消费时如何处理？',
      '死信队列和补偿任务如何设计？',
    ],
    knowledgeCards: ['事务消息', 'Outbox', '重试机制', '死信队列'],
  },
  异常处理: {
    questions: [
      '第三方支付接口超时时如何判断最终状态？',
      '支付成功但通知失败如何补偿？',
      '如何设计对账发现差异后的处理流程？',
      '哪些异常需要人工介入？',
    ],
    knowledgeCards: ['超时查询', '补偿任务', '对账', '人工兜底'],
  },
  性能优化: {
    questions: [
      '高峰期支付请求如何削峰？',
      '热点商户或活动订单如何隔离？',
      '支付链路哪些步骤可以异步化？',
      '如何评估支付接口的容量？',
    ],
    knowledgeCards: ['削峰填谷', '异步化', '容量评估', '限流降级'],
  },
  扩展性设计: {
    questions: [
      '如何支持多个支付渠道快速接入？',
      '渠道路由和降级策略如何设计？',
      '支付产品差异如何避免污染核心流程？',
      '如何设计可观测的渠道适配层？',
    ],
    knowledgeCards: ['策略模式', '渠道路由', '适配层', '可观测性'],
  },
};

export function ProjectTrainingPage() {
  const { id } = useParams<{ id: string }>();
  const projectId = id || '';
  const [activeDimension, setActiveDimension] = useState('');
  const [expandedQuestion, setExpandedQuestion] = useState('');
  const [customQuestion, setCustomQuestion] = useState('');
  const [customQuestions, setCustomQuestions] = useState<Record<string, string[]>>({});
  const projectQuery = useQuery({
    queryKey: ['project-training', projectId],
    queryFn: () => getProjectTraining(projectId),
    enabled: !!projectId,
  });
  const training = projectQuery.data;
  const selectedDimension = activeDimension || training?.activeDimension || training?.dimensions[0] || '幂等设计';
  const selectedContent = dimensionContent[selectedDimension] ?? {
    questions: training?.questions ?? [],
    knowledgeCards: training?.knowledgeCards ?? [],
  };
  const questions = [
    ...selectedContent.questions,
    ...(customQuestions[selectedDimension] ?? []),
  ];

  useEffect(() => {
    if (training?.activeDimension) {
      setActiveDimension(training.activeDimension);
    }
  }, [training?.activeDimension]);

  return (
    <>
      <PageTitle no="5." title={`项目深挖训练 - ${training?.projectName ?? '支付系统'}`} />
      <div className="project-layout">
        <Panel className="step-list">
          <PanelHeader title="深挖维度" />
          {(training?.dimensions ?? []).map((step, index) => (
            <button
              type="button"
              className={step === selectedDimension ? 'active' : ''}
              key={step}
              onClick={() => setActiveDimension(step)}
            >
              {index + 1}. {step}
            </button>
          ))}
        </Panel>
        <Panel className="question-builder">
          <PanelHeader title={selectedDimension} action="AI 生成的问题" />
          {projectQuery.error ? <p className="subtle">项目训练数据加载失败，请检查后端服务。</p> : null}
          {questions.map((question) => (
            <div className="project-question-wrap" key={question}>
              <button
                type="button"
                className="project-question"
                onClick={() => setExpandedQuestion(expandedQuestion === question ? '' : question)}
              >
                <span>{question}</span>
                <ChevronDown size={16} />
              </button>
              {expandedQuestion === question ? (
                <p className="subtle">建议从业务背景、核心方案、异常分支和可观测指标四个角度组织回答。</p>
              ) : null}
            </div>
          ))}
          <div className="custom-question-row">
            <input
              value={customQuestion}
              placeholder="添加自定义问题"
              onChange={(event) => setCustomQuestion(event.target.value)}
            />
            <button
              type="button"
              className="add-question"
              onClick={() => {
                if (!customQuestion.trim()) return;
                setCustomQuestions((prev) => ({
                  ...prev,
                  [selectedDimension]: [...(prev[selectedDimension] ?? []), customQuestion.trim()],
                }));
                setCustomQuestion('');
              }}
            >
              <Plus size={16} />
              添加
            </button>
          </div>
        </Panel>
        <Panel className="practice-panel">
          <PanelHeader title="开始训练" />
          <div className="progress-circle">
            <strong>
              {training?.completedDimensionCount ?? 0}/{training?.totalDimensionCount ?? 0}
            </strong>
            <span>已完成 {training?.completedDimensionCount ?? 0} 个维度</span>
          </div>
          <div className="knowledge-chip-list">
            {selectedContent.knowledgeCards.map((item) => (
              <span key={item}>{item}</span>
            ))}
          </div>
          <Link className="primary-btn" to={`/interviews?project=pay&dimension=${encodeURIComponent(selectedDimension)}`}>
            开始场景问答
          </Link>
        </Panel>
      </div>
    </>
  );
}
