import Anthropic from "@anthropic-ai/sdk";
import { NextRequest, NextResponse } from "next/server";

const MAX_CONTRACT_CHARS = 8000;

function stripCodeFences(raw: string): string {
  const trimmed = raw.trim();
  const match = trimmed.match(/^```(?:json)?\s*([\s\S]*?)\s*```$/i);
  return match ? match[1].trim() : trimmed;
}

export async function POST(req: NextRequest) {
  let body: unknown;
  try {
    body = await req.json();
  } catch {
    return NextResponse.json({ error: "Invalid JSON request body" }, { status: 400 });
  }

  const contractText =
    body && typeof body === "object" && "contractText" in body
      ? (body as { contractText?: unknown }).contractText
      : undefined;

  if (typeof contractText !== "string" || contractText.trim().length < 50) {
    return NextResponse.json({ error: "Contract text too short" }, { status: 400 });
  }

  const apiKey = process.env.ANTHROPIC_API_KEY;
  if (!apiKey) {
    return NextResponse.json(
      { error: "Contract analysis service is not configured" },
      { status: 503 }
    );
  }

  const client = new Anthropic({ apiKey });
  const originalLength = contractText.length;
  const truncated = originalLength > MAX_CONTRACT_CHARS;
  const analyzedText = contractText.slice(0, MAX_CONTRACT_CHARS);

  try {
    const message = await client.messages.create({
      model: "claude-sonnet-4-6",
      max_tokens: 4096,
      messages: [
        {
          role: "user",
          content: `You are an expert contract lawyer. Analyze this contract and return a JSON object with this exact structure:
{
  "summary": "2-3 sentence executive summary",
  "overallRisk": "low",
  "risks": [
    {
      "clause": "exact quote from contract (max 100 chars)",
      "severity": "low",
      "issue": "what is wrong with this clause",
      "suggestion": "how to fix or redline it"
    }
  ],
  "missingClauses": ["list of important clauses that are absent"],
  "positives": ["list of well-drafted provisions"]
}

overallRisk must be one of: low, medium, high
severity must be one of: low, medium, high, critical

Return ONLY valid JSON, no markdown, no explanation.

CONTRACT:
${analyzedText}`,
        },
      ],
    });

    const content = message.content[0];
    if (!content || content.type !== "text") {
      return NextResponse.json({ error: "Unexpected response" }, { status: 500 });
    }

    const result = JSON.parse(stripCodeFences(content.text));
    return NextResponse.json({
      ...result,
      meta: {
        originalLength,
        analyzedLength: analyzedText.length,
        truncated,
      },
    });
  } catch {
    return NextResponse.json({ error: "Failed to parse analysis" }, { status: 500 });
  }
}
