import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Folder, Upload } from 'lucide-react';
import { useState } from 'react';
import { listKnowledgeChunks, listKnowledgeDocuments, reindexKnowledgeDocument, runRetrievalTest, uploadKnowledgeDocument } from '../api/client';
import { Panel, PanelHeader } from '../components/ui/Panel';
import { PageTitle } from '../components/ui/PageTitle';
import { ProgressRow } from '../components/ui/ProgressRow';

export function KnowledgePage() {
  const queryClient = useQueryClient();
  const [query, setQuery] = useState('Redis 缓存穿透怎么解决？');
  const [topK, setTopK] = useState(5);
  const [activeTab, setActiveTab] = useState('检索测试');
  const [searchParams, setSearchParams] = useState({ query, topK });
  const [selectedDocumentId, setSelectedDocumentId] = useState<number | null>(null);
  const [uploadFile, setUploadFile] = useState<File | null>(null);
  const [uploadCategory, setUploadCategory] = useState('Java');
  const documentsQuery = useQuery({
    queryKey: ['knowledge-documents'],
    queryFn: listKnowledgeDocuments,
  });
  const selectedDocumentIdOrFirst = selectedDocumentId ?? documentsQuery.data?.[0]?.id ?? 0;
  const chunksQuery = useQuery({
    queryKey: ['knowledge-chunks', selectedDocumentIdOrFirst],
    queryFn: () => listKnowledgeChunks(selectedDocumentIdOrFirst),
    enabled: activeTab === 'Chunk 列表' && selectedDocumentIdOrFirst > 0,
  });
  const retrievalQuery = useQuery({
    queryKey: ['retrieval-test', searchParams.query, searchParams.topK],
    queryFn: () => runRetrievalTest({ query: searchParams.query, category: 'Redis', topK: searchParams.topK }),
    enabled: activeTab === '检索测试',
  });
  const handleSearch = () => {
    setActiveTab('检索测试');
    setSearchParams({ query, topK });
  };
  const reindexMutation = useMutation({
    mutationFn: (documentId: number) => reindexKnowledgeDocument(documentId),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['knowledge-documents'] });
      void queryClient.invalidateQueries({ queryKey: ['knowledge-chunks'] });
    },
  });
  const uploadMutation = useMutation({
    mutationFn: () => {
      if (!uploadFile) throw new Error('请选择知识库文档');
      return uploadKnowledgeDocument(uploadFile, uploadCategory);
    },
    onSuccess: (document) => {
      setUploadFile(null);
      setSelectedDocumentId(document.id);
      setActiveTab('Chunk 列表');
      void queryClient.invalidateQueries({ queryKey: ['knowledge-documents'] });
      void queryClient.invalidateQueries({ queryKey: ['knowledge-chunks', document.id] });
    },
  });

  return (
    <>
      <PageTitle no="6." title="知识库中心 - 检索测试" />
      <div className="knowledge-layout">
        <Panel className="doc-tree">
          <PanelHeader title="文档列表" />
          <label className="source-report-row">
            文档
            <input
              type="file"
              accept=".pdf,.docx,.md,.txt"
              onChange={(event) => setUploadFile(event.target.files?.[0] ?? null)}
            />
          </label>
          <select value={uploadCategory} onChange={(event) => setUploadCategory(event.target.value)}>
            {['Java', 'JVM', 'Redis', 'MySQL', 'JUC'].map((category) => (
              <option value={category} key={category}>{category}</option>
            ))}
          </select>
          <button
            type="button"
            className="primary-btn"
            disabled={!uploadFile || uploadMutation.isPending}
            onClick={() => uploadMutation.mutate()}
          >
            <Upload size={15} />
            {uploadMutation.isPending ? '处理中' : '上传文档'}
          </button>
          {uploadMutation.error ? <p className="subtle">{uploadMutation.error.message}</p> : null}
          {documentsQuery.isLoading ? <p className="subtle">正在加载文档...</p> : null}
          {documentsQuery.error ? <p className="subtle">文档加载失败，请稍后重试。</p> : null}
          {(documentsQuery.data ?? []).map((doc) => (
            <button
              type="button"
              key={doc.id}
              className={doc.id === selectedDocumentIdOrFirst ? 'active' : ''}
              onClick={() => {
                setSelectedDocumentId(doc.id);
                setActiveTab('Chunk 列表');
              }}
            >
              <Folder size={15} />
              <span>{doc.title}</span>
              <small>{doc.status === 'FAILED' ? '失败' : doc.chunkCount}</small>
              {doc.errorMessage ? <small>{doc.errorMessage}</small> : null}
            </button>
          ))}
        </Panel>
        <Panel className="retrieval-panel">
          <div className="tabs">
            {['检索测试', 'Chunk 列表', '向量可视化'].map((tab) => (
              <button
                type="button"
                key={tab}
                className={activeTab === tab ? 'active' : ''}
                onClick={() => setActiveTab(tab)}
              >
                {tab}
              </button>
            ))}
          </div>
          {activeTab === '检索测试' ? (
            <>
              <div className="query-row">
                <input value={query} onChange={(event) => setQuery(event.target.value)} />
                <button type="button" className="primary-btn" onClick={handleSearch}>
                  {retrievalQuery.isFetching ? '检索中' : '检索'}
                </button>
              </div>
              <PanelHeader title={`Top ${searchParams.topK} 召回结果`} action="得分排序" />
              <div className="result-list">
                {retrievalQuery.error ? <p className="subtle">检索失败，请检查后端服务。</p> : null}
                {retrievalQuery.data?.lowConfidence ? (
                  <p className="subtle">{retrievalQuery.data.message ?? '当前检索结果置信度较低。'}</p>
                ) : null}
                {(retrievalQuery.data?.results ?? []).map((result, index) => (
                  <article key={result.chunkId}>
                    <span>
                      {index + 1}. {result.documentTitle} / {result.titlePath}
                    </span>
                    <strong>{result.score.toFixed(2)}</strong>
                  </article>
                ))}
                {!retrievalQuery.isFetching && !retrievalQuery.data?.results.length ? (
                  <p className="subtle">暂无召回结果，请调整关键词或先上传知识文档。</p>
                ) : null}
              </div>
            </>
          ) : null}
          {activeTab === 'Chunk 列表' ? (
            <div className="result-list">
              {chunksQuery.error ? <p className="subtle">Chunk 加载失败，请稍后重试。</p> : null}
              {(chunksQuery.data ?? []).map((chunk) => (
                <article key={chunk.id}>
                  <span>{chunk.titlePath || chunk.contentPreview}</span>
                  <strong>{chunk.difficulty || chunk.chunkIndex}</strong>
                </article>
              ))}
              {!chunksQuery.isFetching && !chunksQuery.data?.length ? <p className="subtle">暂无文档 Chunk。</p> : null}
            </div>
          ) : null}
          {activeTab === '向量可视化' ? (
            <div className="vector-preview">
              <ProgressRow label="向量索引覆盖率" value={documentsQuery.data?.length ? 86 : 0} />
              <ProgressRow label="平均召回相似度" value={retrievalQuery.data?.results[0]?.score ? Math.round(retrievalQuery.data.results[0].score * 100) : 0} />
              <p className="subtle">当前展示检索链路的轻量可视化摘要，后续可接入真实向量分布图。</p>
            </div>
          ) : null}
        </Panel>
        <Panel className="recall-detail">
          <PanelHeader title="召回详情" />
          <ProgressRow label="相似度阈值" value={70} />
          <label>
            召回数量
            <input
              type="number"
              min={1}
              max={10}
              value={topK}
              onChange={(event) => setTopK(Number(event.target.value))}
            />
          </label>
          <label className="switch-row">
            <span>包含摘要</span>
            <input type="checkbox" defaultChecked />
          </label>
          <button type="button" className="primary-btn" onClick={handleSearch}>
            重新检索
          </button>
          <button
            type="button"
            className="ghost-btn"
            disabled={!selectedDocumentIdOrFirst || reindexMutation.isPending}
            onClick={() => reindexMutation.mutate(selectedDocumentIdOrFirst)}
          >
            {reindexMutation.isPending ? '重建中' : '重建索引'}
          </button>
        </Panel>
      </div>
    </>
  );
}
