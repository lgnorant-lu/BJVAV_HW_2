"use client";

import { useState, useRef, useEffect } from "react";
import { 
    Dialog, 
    DialogContent, 
    DialogHeader, 
    DialogTitle, 
    DialogTrigger 
} from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { MessageSquareText, Send, User, Bot, Loader2 } from "lucide-react";
import { useLanguage } from "@/contexts/LanguageContext";
import { apiClient } from "@/lib/api-client";
import { MarkdownRenderer } from "@/components/markdown-renderer";

interface Message {
    id: string;
    role: "user" | "assistant";
    content: string;
}

interface AIChatDialogProps {
    isButton?: boolean;
}

export function AIChatDialog({ isButton = false }: AIChatDialogProps) {
    const { t } = useLanguage();
    const [messages, setMessages] = useState<Message[]>([]);
    const [input, setInput] = useState("");
    const [loading, setLoading] = useState(false);
    const scrollRef = useRef<HTMLDivElement>(null);
    const [open, setOpen] = useState(false);

    // 监听打开状态
    useEffect(() => {
        if (open) {
            // 给一个微小的延迟确保 DOM 已渲染
            const timer = setTimeout(() => scrollToBottom(), 100);
            return () => clearTimeout(timer);
        }
    }, [open]);

    const scrollToBottom = () => {
        if (scrollRef.current) {
            scrollRef.current.scrollIntoView({ behavior: "smooth", block: "end" });
        }
    };

    useEffect(() => {
        scrollToBottom();
    }, [messages]);

    const handleSend = async () => {
        const trimmedInput = input.trim();
        if (!trimmedInput || loading) return;

        const timestamp = Date.now();
        const userMsg: Message = {
            id: `user-${timestamp}`,
            role: "user",
            content: trimmedInput,
        };

        // 更新状态并清空输入
        setMessages((prev) => [...prev, userMsg]);
        setInput("");
        setLoading(true);

        try {
            const response = await apiClient.post<{ reply: string }>("/api/chat", {
                message: userMsg.content,
                sessionId: "default-session"
            });

            if (response && response.reply) {
                const assistantMsg: Message = {
                    id: `assistant-${Date.now()}`,
                    role: "assistant",
                    content: response.reply,
                };
                setMessages((prev) => [...prev, assistantMsg]);
            } else {
                throw new Error("Empty AI response");
            }
        } catch (error) {
            console.error("Chat error:", error);
            const errorMsg: Message = {
                id: `error-${Date.now()}`,
                role: "assistant",
                content: "抱歉，由于网络波动，我暂时无法回应，请重试。",
            };
            setMessages((prev) => [...prev, errorMsg]);
        } finally {
            setLoading(false);
        }
    };

    const trigger = isButton ? (
        <Button
            variant="outline"
            size="lg"
            className="w-full h-auto py-4 text-base shadow-sm hover:shadow-md transition-all border border-primary/30 hover:border-primary/60 bg-primary/5 hover:bg-primary/10"
        >
            <div className="flex items-center gap-2">
                <MessageSquareText className="h-5 w-5 text-primary" />
                <span className="font-semibold text-primary">{t.app.chatAssistant}</span>
            </div>
        </Button>
    ) : (
        <Button variant="ghost" size="icon" className="rounded-full text-muted-foreground hover:text-primary">
            <MessageSquareText className="h-5 w-5" />
        </Button>
    );

    return (
        <Dialog open={open} onOpenChange={setOpen}>
            <DialogTrigger asChild>
                {trigger}
            </DialogTrigger>
            {/* 使用专门的类名并禁用默认 gap，强制使用 flex 布局 */}
            <DialogContent className="p-0 border-none bg-transparent shadow-none sm:max-w-[600px] h-[80vh] flex flex-col gap-0 overflow-visible">
                <div className="flex flex-col h-full w-full bg-background border rounded-xl overflow-hidden shadow-2xl relative">
                    
                    {/* 自定义 Header：不再依赖 DialogHeader 组件，直接用 flex 布局 */}
                    <div className="flex items-center justify-between p-4 border-b bg-muted/30 shrink-0">
                        <div className="flex items-center gap-2">
                            <MessageSquareText className="h-5 w-5 text-primary" />
                            <span className="font-bold text-base">{t.chat.title}</span>
                        </div>
                    </div>

                    {/* 消息历史区域：使用 flex-1 撑满中间空间 */}
                    <div className="flex-1 overflow-y-auto p-4 custom-scrollbar">
                        <div className="flex flex-col gap-5 min-h-full">
                            {messages.length === 0 && (
                                <div className="flex-1 flex flex-col items-center justify-center opacity-50 space-y-2 py-20">
                                    <Bot className="h-10 w-10 text-muted-foreground" />
                                    <p className="text-sm italic">{t.chat.empty}</p>
                                </div>
                            )}
                            
                            {messages.map((m) => (
                                <div
                                    key={m.id}
                                    className={`flex gap-3 animate-in fade-in duration-300 ${
                                        m.role === "user" ? "flex-row-reverse" : "flex-row"
                                    }`}
                                >
                                    <div
                                        className={`w-8 h-8 rounded-full flex items-center justify-center shrink-0 shadow-sm ${
                                            m.role === "user" ? "bg-primary text-primary-foreground" : "bg-muted text-muted-foreground"
                                        }`}
                                    >
                                        {m.role === "user" ? <User className="h-4 w-4" /> : <Bot className="h-4 w-4" />}
                                    </div>
                                    <div
                                        className={`max-w-[85%] p-3 px-4 rounded-2xl text-sm shadow-sm ${
                                            m.role === "user"
                                                ? "bg-primary text-primary-foreground rounded-tr-none"
                                                : "bg-card text-card-foreground border rounded-tl-none prose-sm"
                                        }`}
                                    >
                                        <MarkdownRenderer 
                                            content={m.content || ""} 
                                            className="max-w-none break-words" 
                                        />
                                    </div>
                                </div>
                            ))}
                            
                            {loading && (
                                <div className="flex gap-3">
                                    <div className="w-8 h-8 rounded-full bg-muted flex items-center justify-center shrink-0">
                                        <Bot className="h-4 w-4" />
                                    </div>
                                    <div className="bg-card border p-3 px-4 rounded-2xl rounded-tl-none flex items-center gap-2 text-sm text-muted-foreground shadow-sm">
                                        <Loader2 className="h-4 w-4 animate-spin" />
                                        <span>{t.chat.thinking}</span>
                                    </div>
                                </div>
                            )}
                            {/* 探针，用于滚动锚定 */}
                            <div ref={scrollRef} className="h-1 shrink-0" />
                        </div>
                    </div>

                    {/* 固定底部的输入框区域 */}
                    <div className="p-4 border-t bg-muted/10 shrink-0">
                        <form
                            onSubmit={(e) => {
                                e.preventDefault();
                                handleSend();
                            }}
                            className="flex gap-2 items-center"
                        >
                            <Input
                                placeholder={t.chat.placeholder}
                                value={input}
                                onChange={(e) => setInput(e.target.value)}
                                disabled={loading}
                                autoFocus
                                className="flex-1 bg-background border-muted-foreground/30 focus-visible:ring-primary h-12 shadow-inner"
                            />
                            <Button 
                                type="submit" 
                                disabled={loading || !input.trim()}
                                size="icon"
                                className="h-12 w-12 rounded-full shrink-0 shadow-md hover:scale-105 active:scale-95 transition-all"
                            >
                                {loading ? <Loader2 className="h-5 w-5 animate-spin" /> : <Send className="h-5 w-5" />}
                            </Button>
                        </form>
                    </div>
                </div>
            </DialogContent>
        </Dialog>
    );
}
