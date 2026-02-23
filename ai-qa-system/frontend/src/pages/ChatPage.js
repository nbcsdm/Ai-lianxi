import React, { useState, useEffect, useRef, useCallback } from 'react';
import ReactMarkdown from 'react-markdown';
import { useAuth } from '../contexts/AuthContext';
import { chatAPI } from '../services/api';

const ChatPage = () => {
  const { user, logout } = useAuth();

  // 对话状态
  const [conversations, setConversations] = useState([]);
  const [currentConversation, setCurrentConversation] = useState(null);
  const [messages, setMessages] = useState([]);
  const [inputValue, setInputValue] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [convPage, setConvPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [copiedId, setCopiedId] = useState(null);
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const messagesEndRef = useRef(null);
  const textareaRef = useRef(null);

  // 滚动到底部
  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  useEffect(() => {
    scrollToBottom();
  }, [messages]);

  // 加载对话列表
  const loadConversations = useCallback(async (page = 0) => {
    try {
      const res = await chatAPI.getConversations(page, 20);
      const data = res.data.data;
      setConversations(data.content);
      setTotalPages(data.totalPages);
      setConvPage(page);
    } catch (err) {
      console.error('加载对话列表失败:', err);
    }
  }, []);

  useEffect(() => {
    loadConversations();
  }, [loadConversations]);

  // 加载对话详情
  const loadConversationDetail = async (convId) => {
    try {
      const res = await chatAPI.getConversationDetail(convId);
      const data = res.data.data;
      setCurrentConversation(data);
      setMessages(data.messages || []);
    } catch (err) {
      console.error('加载对话详情失败:', err);
    }
  };

  // 选择对话
  const selectConversation = (conv) => {
    loadConversationDetail(conv.id);
    setSidebarOpen(false);
  };

  // 新建对话
  const startNewChat = () => {
    setCurrentConversation(null);
    setMessages([]);
    setInputValue('');
    setSidebarOpen(false);
  };

  // 删除对话
  const deleteConversation = async (e, convId) => {
    e.stopPropagation();
    if (!window.confirm('确定要删除这条对话吗？')) return;

    try {
      await chatAPI.deleteConversation(convId);
      if (currentConversation?.id === convId) {
        startNewChat();
      }
      loadConversations(convPage);
    } catch (err) {
      console.error('删除对话失败:', err);
    }
  };

  // 复制消息
  const copyMessage = async (msg) => {
    try {
      await navigator.clipboard.writeText(msg.content);
      setCopiedId(msg.id);
      setTimeout(() => setCopiedId(null), 2000);
    } catch (err) {
      console.error('复制失败:', err);
    }
  };

  // 格式化时间
  const formatTime = (dateStr) => {
    if (!dateStr) return '';
    const date = new Date(dateStr);
    return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' });
  };

  // 发送消息
  const sendMessage = async (content) => {
    const text = (content || inputValue).trim();
    if (!text || isLoading) return;

    const userMessage = {
      id: Date.now(),
      role: 'USER',
      content: text,
      createdAt: new Date().toISOString(),
    };

    setMessages((prev) => [...prev, userMessage]);
    setInputValue('');
    setIsLoading(true);

    // 重置 textarea 高度
    if (textareaRef.current) {
      textareaRef.current.style.height = '44px';
    }

    try {
      const res = await chatAPI.sendMessage({
        message: text,
        conversationId: currentConversation?.id || null,
      });

      const data = res.data.data;

      const assistantMessage = {
        id: Date.now() + 1,
        role: 'ASSISTANT',
        content: data.reply,
        createdAt: data.timestamp,
      };

      setMessages((prev) => [...prev, assistantMessage]);

      if (!currentConversation) {
        setCurrentConversation({ id: data.conversationId, title: text.substring(0, 30) });
      }

      loadConversations(0);
    } catch (err) {
      const errorMessage = {
        id: Date.now() + 1,
        role: 'ASSISTANT',
        content: '抱歉，发送失败: ' + (err.response?.data?.message || '网络错误，请重试'),
        createdAt: new Date().toISOString(),
      };
      setMessages((prev) => [...prev, errorMessage]);
    } finally {
      setIsLoading(false);
    }
  };

  // 处理键盘事件
  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      sendMessage();
    }
  };

  // 自动调整 textarea 高度
  const handleTextareaChange = (e) => {
    setInputValue(e.target.value);
    const textarea = e.target;
    textarea.style.height = '44px';
    textarea.style.height = Math.min(textarea.scrollHeight, 150) + 'px';
  };

  // 快捷建议
  const suggestions = [
    { icon: '💡', text: '用简单语言解释量子计算' },
    { icon: '📝', text: '帮我写一段Python排序算法' },
    { icon: '🎯', text: '如何提高学习效率？' },
    { icon: '🌐', text: '解释什么是微服务架构' },
  ];

  return (
    <div className="app-layout">
      {/* 移动端遮罩 */}
      <div
        className={`sidebar-overlay ${sidebarOpen ? 'visible' : ''}`}
        onClick={() => setSidebarOpen(false)}
      />

      {/* ====== 侧边栏 ====== */}
      <div className={`sidebar ${sidebarOpen ? 'open' : ''}`}>
        <div className="sidebar-header">
          <div className="sidebar-brand">
            <div className="sidebar-brand-icon">🤖</div>
            <div>
              <h2>AI 问答</h2>
              <div className="brand-subtitle">Powered by DeepSeek</div>
            </div>
          </div>
          <button className="new-chat-btn" onClick={startNewChat}>
            <span>＋</span> 新建对话
          </button>
        </div>

        <div className="conversation-list">
          {conversations.length > 0 && (
            <div className="conv-section-label">对话记录</div>
          )}

          {conversations.map((conv) => (
            <div
              key={conv.id}
              className={`conversation-item ${currentConversation?.id === conv.id ? 'active' : ''}`}
              onClick={() => selectConversation(conv)}
            >
              <span className="conv-icon">💬</span>
              <span className="title">{conv.title}</span>
              <button
                className="delete-btn"
                onClick={(e) => deleteConversation(e, conv.id)}
                title="删除对话"
              >
                ✕
              </button>
            </div>
          ))}

          {conversations.length === 0 && (
            <div className="empty-conversations">
              <div className="empty-icon">📭</div>
              <div>还没有对话记录</div>
              <div style={{ marginTop: 4, fontSize: 12 }}>点击上方按钮开始对话</div>
            </div>
          )}

          {totalPages > 1 && (
            <div className="pagination">
              <button
                disabled={convPage === 0}
                onClick={() => loadConversations(convPage - 1)}
              >
                ‹ 上一页
              </button>
              <span className="page-info">
                {convPage + 1}/{totalPages}
              </span>
              <button
                disabled={convPage >= totalPages - 1}
                onClick={() => loadConversations(convPage + 1)}
              >
                下一页 ›
              </button>
            </div>
          )}
        </div>

        <div className="sidebar-footer">
          <div className="user-card">
            <div className="user-info">
              <div className="user-avatar">
                {(user?.nickname || user?.username || '?')[0].toUpperCase()}
              </div>
              <div className="user-details">
                <span className="user-name">{user?.nickname || user?.username}</span>
                <span className="user-status">在线</span>
              </div>
            </div>
            <button className="logout-btn" onClick={logout}>
              退出
            </button>
          </div>
        </div>
      </div>

      {/* ====== 聊天主区域 ====== */}
      <div className="chat-area">
        <div className="chat-header">
          <button
            className="mobile-menu-btn"
            onClick={() => setSidebarOpen(true)}
          >
            ☰
          </button>
          <div className="chat-header-icon">
            {currentConversation ? '💬' : '✨'}
          </div>
          <div className="chat-header-info">
            <div className="chat-header-title">
              {currentConversation ? currentConversation.title : '新对话'}
            </div>
            <div className="chat-header-subtitle">
              {currentConversation
                ? `${messages.length} 条消息`
                : '开始一段新的对话'}
            </div>
          </div>
        </div>

        <div className="chat-messages">
          {messages.length === 0 && !currentConversation ? (
            <div className="welcome-screen">
              <div className="welcome-logo-wrapper">
                <div className="logo">🤖</div>
                <div className="welcome-logo-ring" />
              </div>
              <h2>AI 智能问答助手</h2>
              <p>
                您好！我是您的 AI 智能问答助手，可以帮您解答问题、编写代码、分析问题。
                支持多轮对话，历史记录自动保存。
              </p>
              <div className="welcome-suggestions">
                {suggestions.map((s, i) => (
                  <div
                    key={i}
                    className="suggestion-card"
                    onClick={() => sendMessage(s.text)}
                  >
                    <span className="suggestion-icon">{s.icon}</span>
                    <span className="suggestion-text">{s.text}</span>
                  </div>
                ))}
              </div>
            </div>
          ) : (
            messages.map((msg) => (
              <div key={msg.id} className={`message ${msg.role.toLowerCase()}`}>
                <div className="message-avatar">
                  {msg.role === 'USER' ? '👤' : '🤖'}
                </div>
                <div className="message-bubble">
                  <div className="message-content">
                    {msg.role === 'ASSISTANT' ? (
                      <ReactMarkdown>{msg.content}</ReactMarkdown>
                    ) : (
                      msg.content
                    )}
                  </div>
                  <div className="message-meta">
                    <span className="message-time">{formatTime(msg.createdAt)}</span>
                    {msg.role === 'ASSISTANT' && (
                      <button
                        className={`message-copy-btn ${copiedId === msg.id ? 'copied' : ''}`}
                        onClick={() => copyMessage(msg)}
                        title="复制内容"
                      >
                        {copiedId === msg.id ? '✓ 已复制' : '📋 复制'}
                      </button>
                    )}
                  </div>
                </div>
              </div>
            ))
          )}

          {isLoading && (
            <div className="message assistant">
              <div className="message-avatar">🤖</div>
              <div className="message-bubble">
                <div className="message-content">
                  <div className="typing-indicator">
                    <span></span>
                    <span></span>
                    <span></span>
                    <span className="typing-label">思考中...</span>
                  </div>
                </div>
              </div>
            </div>
          )}

          <div ref={messagesEndRef} />
        </div>

        <div className="chat-input-area">
          <div className="chat-input-wrapper">
            <textarea
              ref={textareaRef}
              value={inputValue}
              onChange={handleTextareaChange}
              onKeyDown={handleKeyDown}
              placeholder="输入您的问题..."
              disabled={isLoading}
              rows={1}
            />
            <div className="input-actions">
              <button
                className="send-btn"
                onClick={() => sendMessage()}
                disabled={!inputValue.trim() || isLoading}
                title="发送消息"
              >
                ➤
              </button>
            </div>
          </div>
          <div className="input-hint">
            Enter 发送 · Shift + Enter 换行 · 由 DeepSeek R1 驱动
          </div>
        </div>
      </div>
    </div>
  );
};

export default ChatPage;
