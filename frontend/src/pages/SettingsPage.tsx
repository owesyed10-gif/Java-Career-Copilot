import { useMutation, useQuery } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { getSettings, saveSettings } from '../api/client';
import { Panel, PanelHeader } from '../components/ui/Panel';
import { PageTitle } from '../components/ui/PageTitle';

export function SettingsPage() {
  const [activeTab, setActiveTab] = useState('偏好设置');
  const [settingsDraft, setSettingsDraft] = useState({
    answerMode: 'text',
    interviewStyle: 'strict',
    followUpDepth: 'middle',
    visiblePanels: {
      hitPoints: false,
      missingPoints: false,
      referenceAnswer: false,
    },
  });
  const [activeTheme, setActiveTheme] = useState('浅色（默认）');
  const [saved, setSaved] = useState(false);

  const settingsQuery = useQuery({
    queryKey: ['settings'],
    queryFn: getSettings,
  });
  const settings = settingsQuery.data;

  useEffect(() => {
    if (!settings) return;
    setSettingsDraft({
      answerMode: settings.answerMode,
      interviewStyle: settings.interviewStyle,
      followUpDepth: settings.followUpDepth,
      visiblePanels: settings.visiblePanels,
    });
    setActiveTheme(settings.themes.find((theme) => theme.active)?.label ?? '浅色（默认）');
  }, [settings]);

  const saveMutation = useMutation({
    mutationFn: () => saveSettings({
      answerMode: settingsDraft.answerMode,
      interviewStyle: settingsDraft.interviewStyle,
      followUpDepth: settingsDraft.followUpDepth,
      visiblePanels: settingsDraft.visiblePanels,
      activeTheme,
    }),
    onSuccess: () => {
      setSaved(true);
      setTimeout(() => setSaved(false), 2000);
    },
  });

  return (
    <>
      <PageTitle no="8." title="设置中心" />
      <div className="settings-layout">
        <Panel>
          <div className="tabs">
            {['个人设置', '偏好设置', '面试设置', '通知设置', '账号安全'].map((tab) => (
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
          <h3>{activeTab}</h3>
          {settingsQuery.error ? <p className="subtle">设置加载失败，请检查后端服务。</p> : null}
          <div className="form-grid">
            <label>
              回答方式
              <select
                value={settingsDraft.answerMode}
                onChange={(event) => setSettingsDraft((prev) => ({ ...prev, answerMode: event.target.value }))}
              >
                <option value="text">文字回答</option>
                <option value="voice">语音回答</option>
              </select>
            </label>
            <label>
              AI 提问风格
              <select
                value={settingsDraft.interviewStyle}
                onChange={(event) => setSettingsDraft((prev) => ({ ...prev, interviewStyle: event.target.value }))}
              >
                <option value="strict">严谨专业</option>
                <option value="coach">教练模式</option>
              </select>
            </label>
            <label>
              追问深度
              <select
                value={settingsDraft.followUpDepth}
                onChange={(event) => setSettingsDraft((prev) => ({ ...prev, followUpDepth: event.target.value }))}
              >
                <option value="light">浅层</option>
                <option value="middle">中等</option>
                <option value="deep">深度</option>
              </select>
            </label>
          </div>
          <div className="settings-checks">
            <label>
              <input
                type="checkbox"
                checked={settingsDraft.visiblePanels.hitPoints}
                onChange={(event) => setSettingsDraft((prev) => ({
                  ...prev,
                  visiblePanels: { ...prev.visiblePanels, hitPoints: event.target.checked },
                }))}
              /> 命中知识点
            </label>
            <label>
              <input
                type="checkbox"
                checked={settingsDraft.visiblePanels.missingPoints}
                onChange={(event) => setSettingsDraft((prev) => ({
                  ...prev,
                  visiblePanels: { ...prev.visiblePanels, missingPoints: event.target.checked },
                }))}
              /> 缺失知识点
            </label>
            <label>
              <input
                type="checkbox"
                checked={settingsDraft.visiblePanels.referenceAnswer}
                onChange={(event) => setSettingsDraft((prev) => ({
                  ...prev,
                  visiblePanels: { ...prev.visiblePanels, referenceAnswer: event.target.checked },
                }))}
              /> 参考答案
            </label>
          </div>
          <button
            type="button"
            className="primary-btn"
            style={{ marginTop: 16 }}
            onClick={() => saveMutation.mutate()}
            disabled={saveMutation.isPending}
          >
            {saveMutation.isPending ? '保存中...' : saved ? '已保存' : '保存设置'}
          </button>
          {saveMutation.error ? <p className="subtle">保存失败：{saveMutation.error.message}</p> : null}
        </Panel>
        <Panel className="theme-panel">
          <PanelHeader title="主题设置" />
          <div className="theme-grid">
            {(settings?.themes ?? []).map((theme) => (
              <button
                type="button"
                key={theme.label}
                className={activeTheme === theme.label ? 'active' : ''}
                onClick={() => setActiveTheme(theme.label)}
              >
                <span style={{ background: theme.color }} />
                {theme.label}
              </button>
            ))}
          </div>
          <PanelHeader title="接口约定" />
          <div className="endpoint-list">
            {(settings?.endpoints ?? []).map((endpoint) => (
              <code key={endpoint}>{endpoint}</code>
            ))}
          </div>
        </Panel>
      </div>
    </>
  );
}