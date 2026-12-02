import React, { useEffect, useMemo } from "react";

function formatWarningMessage(rawMessage) {
    if (!rawMessage) return "";

    return String(rawMessage)
        .replace(/\r\n/g, "\n")
        // '⚠️' 앞에 줄바꿈이 없으면 줄바꿈을 넣어 항목별로 분리
        .replace(/([^\n])\s*(⚠️)/g, "$1\n$2")
        // 연속 빈 줄은 최대 2줄까지만 정리
        .replace(/\n{3,}/g, "\n\n")
        .trim();
}

export default function AllergyWarningModal({
                                                open,
                                                message,
                                                allergens = [],
                                                onConfirm,
                                                onCancel,
                                            }) {
    // ESC 키로 닫을 수 있게 편의성 추가
    useEffect(() => {
        if (!open) return;

        const handleKeyDown = (e) => {
            if (e.key === "Escape") {
                onCancel?.();
            }
        };

        window.addEventListener("keydown", handleKeyDown);
        return () => window.removeEventListener("keydown", handleKeyDown);
    }, [open, onCancel]);

    const formattedMessage = useMemo(
        () => formatWarningMessage(message),
        [message]
    );

    if (!open) return null;

    return (
        <div
            role="dialog"
            aria-modal="true"
            aria-labelledby="allergy-modal-title"
            onClick={onCancel}
            style={{
                position: "fixed",
                inset: 0,
                backgroundColor: "rgba(0, 0, 0, 0.5)",
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                zIndex: 9999,
                padding: "16px",
            }}
        >
            <div
                onClick={(e) => e.stopPropagation()}
                style={{
                    width: "100%",
                    maxWidth: "460px",
                    maxHeight: "85vh",
                    overflowY: "auto",
                    backgroundColor: "#ffffff",
                    borderRadius: "12px",
                    padding: "24px",
                    boxShadow: "0 12px 30px rgba(0, 0, 0, 0.2)",
                    textAlign: "left",
                }}
            >
                <h3
                    id="allergy-modal-title"
                    style={{
                        marginTop: 0,
                        marginBottom: "12px",
                        fontSize: "18px",
                        lineHeight: 1.4,
                    }}
                >
                    ⚠️ 알레르기 주의 안내
                </h3>

                <p
                    style={{
                        marginTop: 0,
                        marginBottom: "16px",
                        fontSize: "14px",
                        lineHeight: 1.65,
                        whiteSpace: "pre-line",
                        wordBreak: "keep-all",
                    }}
                >
                    {formattedMessage ||
                        "등록된 반려동물에게 알레르기 유발 가능성이 있는 성분이 포함되어 있습니다."}
                </p>

                {allergens.length > 0 && (
                    <div
                        style={{
                            backgroundColor: "#fff8f6",
                            border: "1px solid #ffd6cc",
                            borderRadius: "8px",
                            padding: "10px 12px",
                            marginBottom: "18px",
                        }}
                    >
                        <strong style={{ display: "block", marginBottom: "6px", fontSize: "14px" }}>
                            감지된 성분
                        </strong>
                        <ul style={{ margin: 0, paddingLeft: "18px" }}>
                            {allergens.map((item, idx) => (
                                <li key={`${item}-${idx}`} style={{ marginBottom: "2px" }}>
                                    {item}
                                </li>
                            ))}
                        </ul>
                    </div>
                )}

                <div
                    style={{
                        display: "flex",
                        justifyContent: "flex-end",
                        gap: "8px",
                    }}
                >
                    <button
                        type="button"
                        onClick={onCancel}
                        style={{
                            padding: "8px 14px",
                            borderRadius: "8px",
                            border: "1px solid #d0d7de",
                            backgroundColor: "#ffffff",
                            cursor: "pointer",
                        }}
                    >
                        취소
                    </button>

                    <button
                        type="button"
                        onClick={onConfirm}
                        style={{
                            padding: "8px 14px",
                            borderRadius: "8px",
                            border: "none",
                            backgroundColor: "#e5484d",
                            color: "#ffffff",
                            fontWeight: 600,
                            cursor: "pointer",
                        }}
                    >
                        그래도 진행하기
                    </button>
                </div>
            </div>
        </div>
    );
}