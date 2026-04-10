# PortfolioPulse — Functional Requirements (MVP)

## 1. Portfolio Input

- Users can enter their portfolio **manually** by providing stock ticker + units held (no purchase price in MVP)
- Users can alternatively **upload a CSV file** with the same fields (ticker, units)
- Supported markets: **US common stocks** (NYSE/NASDAQ) and **India common stocks** (NSE, using `.NS` suffix convention)
- No user authentication — sessions are **stateless** (no login, no saved portfolios)

## 2. Market Data

- Data source: **Yahoo Finance REST API** (via `yahoofinancejava` Maven library)
- Valuation frequency: **End-of-day (EOD)** prices — no real-time streaming
- Data fetched per stock: current price, sector, industry, market cap category, beta
- No historical time-series computation in MVP — beta is consumed directly from Yahoo Finance

## 3. Risk Scoring

The app computes **5 sub-scores**, each on a 0–100 scale (higher = lower risk / better), combined into a single **Overall Portfolio Risk Score**.

### 3.1 Concentration Risk
- Measures over-indexing on a single stock
- Uses the **Herfindahl-Hirschman Index (HHI)** on portfolio weight distribution
- High concentration in one ticker = low score

### 3.2 Sector Diversification
- Measures spread across GICS sectors (Technology, Finance, Energy, Healthcare, etc.)
- A portfolio with stocks across 5+ sectors scores higher than one clustered in 1–2 sectors
- Sector info sourced from Yahoo Finance per ticker

### 3.3 Market Cap Distribution
- Measures the balance between Large-cap, Mid-cap, and Small-cap holdings
- A diversified cap mix scores higher; all-large-cap or all-small-cap scores lower

### 3.4 Volatility Score (Beta-Weighted)
- **Formula:** `Portfolio Beta = Σ (stock_weight_i × beta_i)`
  - where `stock_weight_i = (units_i × current_price_i) / total_portfolio_value`
- Beta sourced from Yahoo Finance per ticker
- Scored against thresholds:
  | Portfolio Beta | Score Range | Label |
  |---|---|---|
  | < 0.5 | 90–100 | Very Conservative |
  | 0.5 – 0.8 | 70–89 | Conservative |
  | 0.8 – 1.1 | 50–69 | Moderate |
  | 1.1 – 1.5 | 30–49 | Aggressive |
  | > 1.5 | 0–29 | Very Aggressive |

### 3.5 Benchmark Similarity Score
- Compares the user's sector allocation to the sector composition of the **10 reference benchmarks**
- Finds the closest matching benchmark using a similarity metric (e.g., cosine similarity on sector weight vectors)
- Outputs: closest benchmark name + similarity percentage

## 4. Benchmarks (Top 10)

| # | Benchmark | Market | Ticker |
|---|---|---|---|
| 1 | S&P 500 | US | ^GSPC / SPY |
| 2 | NASDAQ 100 | US | ^NDX / QQQ |
| 3 | Dow Jones Industrial Avg | US | ^DJI / DIA |
| 4 | Russell 2000 | US | ^RUT / IWM |
| 5 | S&P 500 Growth | US | IVW |
| 6 | S&P 500 Value | US | IVE |
| 7 | Nifty 50 | India | ^NSEI |
| 8 | Sensex | India | ^BSESN |
| 9 | Nifty Next 50 | India | ^NSMIDCP |
| 10 | Nifty Midcap 100 | India | NIFTYMIDCAP100.NS |

Benchmark sector compositions are seeded into H2 at startup (static data, updated periodically).

## 5. Recommendations

- The app provides **actionable recommendations** per sub-score, not just raw numbers
- Examples:
  - "Your portfolio is 62% in Technology. Consider adding exposure to Healthcare or Financials."
  - "Your portfolio beta is 1.8 — significantly more volatile than the market. Consider adding defensive stocks."
  - "Your top holding (AAPL) represents 45% of your portfolio. Diversifying could reduce concentration risk."

## 6. Visualizations

| Chart | Description |
|---|---|
| **Risk Gauge Dial** | Needle-style dial showing overall portfolio risk score (0–100) |
| **Sector Pie Chart** | Breakdown of portfolio value by sector |
| **Benchmark Comparison Bar Chart** | Side-by-side sector allocation: user portfolio vs closest benchmark |

## 7. Out of Scope for MVP

- User authentication and portfolio persistence
- Purchase price / cost basis tracking
- Real-time price streaming
- International markets beyond US and India
- Crypto, ETFs, mutual funds, bonds
- Portfolio simulation or "what-if" analysis
- Mobile-native app (web only)
