"""Build các service B2-B5 từ bản bài đã nộp + overlay B6 vào thư mục sinh lại.
Không ghi vào source/target của bài 1–5. Chạy tuần tự."""
import argparse
from pathlib import Path
import shutil
import subprocess
import os

HERE=Path(__file__).resolve().parent
ROOT=HERE.parent
STAGE=HERE/'runtime'/'build'
def main():
    ap=argparse.ArgumentParser();ap.add_argument('--offline',action='store_true');ap.add_argument('--modules',nargs='+',type=int,default=[2,3,4,5,6]);a=ap.parse_args()
    if any(n not in range(2,7) for n in a.modules):raise SystemExit('Modules must be 2–6.')
    for n in a.modules:
        rel=Path(f'buoi_{n}')/'demo'
        if n!=6:
            origin=ROOT/rel; dest=STAGE/rel
            # Only remove generated staging for this exact module; source and
            # timestamped QA DBs are outside this checked target.
            expected=STAGE.resolve()/rel
            if dest.resolve()!=expected or not dest.resolve().is_relative_to(STAGE.resolve()) or STAGE.resolve()!=HERE.resolve()/'runtime'/'build':
                raise RuntimeError(f'Unsafe staging path: {dest}')
            if dest.exists():shutil.rmtree(dest)

            # Copy only source and Maven wrapper, never DB, target, or Git history.
            for name in ['src','.mvn','mvnw','mvnw.cmd','pom.xml']:
                src=origin/name
                if src.is_dir():shutil.copytree(src,dest/name,dirs_exist_ok=True)
                else:
                    dest.mkdir(parents=True,exist_ok=True);shutil.copy2(src,dest/name)
            overrides=HERE/'compat'/rel
            if overrides.exists():shutil.copytree(overrides,dest,dirs_exist_ok=True)
        else:dest=HERE/'demo'
        flags=['-o'] if a.offline else []
        if n==5:flags+=['-Dtest=WorkflowOrderReportTest']
        elif n!=6:flags+=['-DskipTests']
        print(f'BUILD B{n}: {dest}',flush=True)
        subprocess.run(['cmd.exe','/d','/c','mvnw.cmd',*flags,*(['clean'] if n==6 else []),'package'],cwd=dest,check=True)
    print('BUILD PASS',flush=True)
if __name__=='__main__':main()
