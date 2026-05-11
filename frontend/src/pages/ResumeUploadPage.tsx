import { useMutation } from '@tanstack/react-query';
import { FileUp, Upload } from 'lucide-react';
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { uploadResume } from '../api/client';
import { Panel, PanelHeader } from '../components/ui/Panel';
import { PageTitle } from '../components/ui/PageTitle';

export function ResumeUploadPage() {
  const navigate = useNavigate();
  const [file, setFile] = useState<File | null>(null);
  const uploadMutation = useMutation({
    mutationFn: () => {
      if (!file) throw new Error('请选择简历文件');
      return uploadResume(file);
    },
    onSuccess: (data) => navigate(`/resumes/${data.resumeId}/analysis`),
  });

  return (
    <>
      <PageTitle no="4." title="简历中心 - 上传简历" />
      <div className="knowledge-layout">
        <Panel className="resume-main">
          <PanelHeader title="上传 Java 开发者简历" />
          <label className="source-report-row">
            简历文件
            <input
              type="file"
              accept=".pdf,.docx,.md,.txt"
              onChange={(event) => setFile(event.target.files?.[0] ?? null)}
            />
          </label>
          {file ? <p className="subtle">已选择：{file.name}</p> : null}
          {uploadMutation.error ? <p className="subtle">{uploadMutation.error.message}</p> : null}
          <button
            type="button"
            className="primary-btn"
            disabled={!file || uploadMutation.isPending}
            onClick={() => uploadMutation.mutate()}
          >
            <Upload size={16} />
            {uploadMutation.isPending ? '上传中' : '上传并解析'}
          </button>
        </Panel>
        <Panel>
          <FileUp size={28} />
          <h3>支持 PDF、DOCX、Markdown 和 TXT</h3>
          <p className="subtle">上传完成后进入解析结果页，可继续执行 AI 结构化分析和项目深挖。</p>
        </Panel>
      </div>
    </>
  );
}
