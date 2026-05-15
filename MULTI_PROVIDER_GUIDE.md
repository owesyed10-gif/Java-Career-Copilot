# 多AI Provider配置指南

本项目支持同时配置多个AI服务商（智谱、硅基流动、DeepSeek），可以灵活切换使用。

## 支持的Provider

### LLM（大语言模型）
1. **智谱 AI (zhipu)**: glm-4-flash（永久免费）
2. **硅基流动 (siliconflow)**: Qwen2.5-7B（永久免费）⭐推荐
3. **DeepSeek**: deepseek-chat（永久免费）

### Embedding（向量模型）
1. **智谱 AI (zhipu)**: embedding-2（有免费额度）
2. **硅基流动 (siliconflow)**: bge-m3（永久免费）⭐推荐
3. **DeepSeek**: deepseek-embedding（新用户免费额度）

## 配置步骤

### 1. 复制环境变量文件

```bash
cp .env.example .env
```

### 2. 填写API Key

在`.env`文件中填写你选择的Provider的API Key：

```bash
# 选择默认LLM Provider（推荐硅基流动）
LLM_DEFAULT_PROVIDER=siliconflow

# 硅基流动配置
SILICONFLOW_API_KEY=your-siliconflow-api-key-here

# 选择默认Embedding Provider（推荐硅基流动）
EMBEDDING_DEFAULT_PROVIDER=siliconflow

# 硅基流动Embedding配置（使用同一个API Key）
SILICONFLOW_EMBEDDING_ENABLED=true
```

### 3. 启用/禁用Provider

通过设置`enabled`参数来控制是否启用某个Provider：

```bash
# 启用智谱LLM
ZHIPU_LLM_ENABLED=true

# 禁用DeepSeek LLM
DEEPSEEK_LLM_ENABLED=false
```

## Provider优先级

系统会按照以下逻辑选择Provider：

1. 使用配置的`default-provider`
2. 如果默认Provider不可用（未启用或API Key为空），自动切换到第一个可用的Provider
3. 如果所有Provider都不可用，抛出异常

## 各Provider配置详情

### 智谱 AI

```bash
# LLM配置
ZHIPU_LLM_ENABLED=true
ZHIPU_API_KEY=your-zhipu-api-key
ZHIPU_MODEL=glm-4-flash

# Embedding配置
ZHIPU_EMBEDDING_ENABLED=true
ZHIPU_EMBEDDING_MODEL=embedding-2
ZHIPU_EMBEDDING_DIMENSION=1536
```

**获取API Key**: https://open.bigmodel.cn/

### 硅基流动 ⭐推荐

```bash
# LLM配置
SILICONFLOW_LLM_ENABLED=true
SILICONFLOW_API_KEY=your-siliconflow-api-key
SILICONFLOW_MODEL=Qwen/Qwen2.5-7B-Instruct

# Embedding配置
SILICONFLOW_EMBEDDING_ENABLED=true
SILICONFLOW_EMBEDDING_MODEL=BAAI/bge-m3
SILICONFLOW_EMBEDDING_DIMENSION=1024
```

**获取API Key**: https://cloud.siliconflow.cn/

**优势**:
- LLM和Embedding都永久免费
- bge-m3是多语言模型，对中文技术文档支持更好
- API稳定性好

### DeepSeek

```bash
# LLM配置
DEEPSEEK_LLM_ENABLED=true
DEEPSEEK_API_KEY=your-deepseek-api-key
DEEPSEEK_MODEL=deepseek-chat

# Embedding配置
DEEPSEEK_EMBEDDING_ENABLED=true
DEEPSEEK_EMBEDDING_MODEL=deepseek-embedding
DEEPSEEK_EMBEDDING_DIMENSION=1536
```

**获取API Key**: https://platform.deepseek.com/

## 切换Provider

只需修改`.env`文件中的默认Provider设置：

```bash
# 切换到智谱
LLM_DEFAULT_PROVIDER=zhipu
EMBEDDING_DEFAULT_PROVIDER=zhipu

# 切换到DeepSeek
LLM_DEFAULT_PROVIDER=deepseek
EMBEDDING_DEFAULT_PROVIDER=deepseek
```

然后重启应用即可。

## 注意事项

1. **API Key安全**: 不要将`.env`文件提交到Git仓库
2. **维度匹配**: 不同Embedding模型的维度不同，确保数据库pgvector扩展支持相应维度
3. **成本控制**: 虽然这些服务都有免费额度，但建议监控使用情况
4. **性能差异**: 不同Provider的响应速度和稳定性可能有所不同

## 故障排查

### 问题1: 提示"No available LLM provider configured"

**原因**: 所有Provider都未配置API Key或未启用

**解决**: 
- 检查`.env`文件中至少有一个Provider的API Key已填写
- 确保对应的`*_ENABLED=true`

### 问题2: Embedding维度不匹配

**原因**: 切换了Embedding Provider，但数据库中的向量维度与新模型不匹配

**解决**:
- 智谱和DeepSeek都是1536维
- 硅基流动bge-m3是1024维
- 需要重新生成知识库向量或调整数据库schema

### 问题3: API调用失败

**原因**: API Key无效或网络问题

**解决**:
- 检查API Key是否正确
- 查看日志中的详细错误信息
- 测试API连接是否正常

## 推荐配置

对于大多数用户，推荐使用**硅基流动**作为默认Provider：

```bash
LLM_DEFAULT_PROVIDER=siliconflow
EMBEDDING_DEFAULT_PROVIDER=siliconflow

SILICONFLOW_API_KEY=your-api-key
SILICONFLOW_LLM_ENABLED=true
SILICONFLOW_EMBEDDING_ENABLED=true
```

这样可以享受永久免费的服务，且bge-m3对中文技术文档的支持更好。
