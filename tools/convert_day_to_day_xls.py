#!/usr/bin/env python3
"""Convert a "Day To Day Expenses" Excel export into DayToDay's import CSV.

The Play Store app "Day To Day Expenses" (com.seshadri.padmaja.expense) exports
an old-style BIFF .xls workbook named ``day-to-day-expenses-excel.xls`` with a
single ``Transactions`` sheet and these columns:

    Date | Purpose | Income | Expense | Category | Description | Account

DayToDay imports a UTF-8 CSV with the slightly different column set below:

    Date | Type | Category | Amount | Purpose | Description | Account

Usage:
    pip install xlrd
    python tools/convert_day_to_day_xls.py day-to-day-expenses-excel.xls out.csv

The resulting CSV contains personal financial data - do not commit it.
"""

from __future__ import annotations

import argparse
import csv
import datetime as dt
import sys
from decimal import Decimal, InvalidOperation, ROUND_HALF_UP
from pathlib import Path

import xlrd

EXPECTED_SOURCE_HEADERS = [
    "date",
    "purpose",
    "income",
    "expense",
    "category",
    "description",
    "account",
]
OUTPUT_HEADERS = [
    "Date",
    "Type",
    "Category",
    "Amount",
    "Purpose",
    "Description",
    "Account",
]
DATE_FORMATS = ("%d-%m-%Y", "%d/%m/%Y", "%Y-%m-%d")


def parse_date(value, datemode: int) -> dt.date:
    if isinstance(value, (int, float)) and not isinstance(value, bool):
        return xlrd.xldate_as_datetime(value, datemode).date()
    text = str(value).strip()
    for fmt in DATE_FORMATS:
        try:
            return dt.datetime.strptime(text, fmt).date()
        except ValueError:
            continue
    raise ValueError(f"unrecognised date: {value!r}")


def parse_amount(value) -> Decimal | None:
    if isinstance(value, (int, float)) and not isinstance(value, bool):
        return Decimal(str(value))
    text = str(value).strip().replace(",", "")
    if not text:
        return None
    try:
        return Decimal(text)
    except InvalidOperation as exc:
        raise ValueError(f"unrecognised amount: {value!r}") from exc


def convert(source: Path, target: Path) -> dict:
    workbook = xlrd.open_workbook(str(source))
    sheet = workbook.sheet_by_index(0)
    if sheet.nrows == 0:
        raise ValueError("The workbook is empty")

    headers = [str(sheet.cell_value(0, c)).strip().lower() for c in range(sheet.ncols)]
    if headers[: len(EXPECTED_SOURCE_HEADERS)] != EXPECTED_SOURCE_HEADERS:
        raise ValueError(
            "Unexpected header row. Expected "
            f"{EXPECTED_SOURCE_HEADERS}, got {headers}"
        )

    counts = {"Income": 0, "Expense": 0}
    totals = {"Income": Decimal("0"), "Expense": Decimal("0")}
    rows_written = 0
    first_date: dt.date | None = None
    last_date: dt.date | None = None

    with target.open("w", encoding="utf-8-sig", newline="") as handle:
        writer = csv.writer(handle)
        writer.writerow(OUTPUT_HEADERS)

        for r in range(1, sheet.nrows):
            values = [sheet.cell_value(r, c) for c in range(sheet.ncols)]
            if all(str(v).strip() == "" for v in values):
                continue

            date_value, purpose, income_raw, expense_raw, category, description, account = values
            date = parse_date(date_value, workbook.datemode)
            income = parse_amount(income_raw)
            expense = parse_amount(expense_raw)

            if (income is None) == (expense is None):
                raise ValueError(
                    f"Row {r + 1}: expected exactly one of Income/Expense to be filled"
                )
            if income is not None:
                kind, amount = "Income", income
            else:
                kind, amount = "Expense", expense

            if amount <= 0:
                raise ValueError(f"Row {r + 1}: amount must be positive, got {amount}")

            category_name = str(category).strip() or "Uncategorized"
            writer.writerow(
                [
                    date.isoformat(),
                    kind,
                    category_name,
                    str(amount.quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)),
                    str(purpose).strip(),
                    str(description).strip(),
                    str(account).strip() or "Primary Account",
                ]
            )
            counts[kind] += 1
            totals[kind] += amount
            rows_written += 1
            first_date = date if first_date is None or date < first_date else first_date
            last_date = date if last_date is None or date > last_date else last_date

    return {
        "rows": rows_written,
        "counts": counts,
        "totals": totals,
        "first_date": first_date,
        "last_date": last_date,
        "output": target,
    }


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("source", type=Path, help="day-to-day-expenses-excel.xls")
    parser.add_argument("target", type=Path, help="output CSV path")
    args = parser.parse_args(argv)

    result = convert(args.source, args.target)
    print(
        "Wrote {rows} transactions ({inc} income, {exp} expense) from {first} to {last} "
        "into {output}".format(
            rows=result["rows"],
            inc=result["counts"]["Income"],
            exp=result["counts"]["Expense"],
            first=result["first_date"],
            last=result["last_date"],
            output=result["output"],
        )
    )
    print(
        "Income total: {:.2f}, Expense total: {:.2f}".format(
            result["totals"]["Income"], result["totals"]["Expense"]
        )
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
