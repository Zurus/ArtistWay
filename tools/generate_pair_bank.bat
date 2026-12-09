@echo off
if "%TMDB_API_KEY%"=="" (
  echo TMDB_API_KEY is not set. Run first: set "TMDB_API_KEY=YOUR_KEY"
  exit /b 1
)
python generate_pair_bank.py --depth3 --yes
