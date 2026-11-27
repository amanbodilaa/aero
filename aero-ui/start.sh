#!/bin/bash
echo "Starting Aero Service Cost Optimization Prototype..."
open http://localhost:8000 2>/dev/null || xdg-open http://localhost:8000 2>/dev/null &
python3 -m http.server 8000 || python -m http.server 8000
