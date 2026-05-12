#!/bin/bash
mkdir -p outputs

echo "=== Iniciando bateria de pedidos progressivos ==="

# ===================================================
# Fractals (Julia set) - 10 pedidos
# Parâmetros: w (width), h (height), iterations
# Ordem crescente de complexidade (área * iterações)
# ===================================================
echo "--- Fractals ---"
fractal_tests=(
    "w=20&h=20&iterations=10"
    "w=40&h=40&iterations=20"
    "w=60&h=60&iterations=30"
    "w=80&h=80&iterations=50"
    "w=100&h=100&iterations=70"
    "w=120&h=120&iterations=100"
    "w=150&h=150&iterations=150"
    "w=200&h=200&iterations=200"
    "w=250&h=250&iterations=300"
    "w=300&h=300&iterations=400"
)

for i in "${!fractal_tests[@]}"; do
    params="${fractal_tests[$i]}"
    echo "Pedido $((i+1))/10: fractals?$params"
    curl -s "http://localhost:8000/fractals?$params" -o outputs/fractal_$((i+1)).png
    echo "  -> guardado outputs/fractal_$((i+1)).png"
    sleep 1
done

# ===================================================
# Gray-Scott - 10 pedidos
# Parâmetros: size, maxIterations, f, k, stopOnExtinction, seedMode
# Ordem crescente: size^2 * maxIterations
# ===================================================
echo "--- Gray-Scott ---"
grayscott_tests=(
    "size=32&maxIterations=500&f=0.030&k=0.062&stopOnExtinction=false&seedMode=stripe"
    "size=40&maxIterations=800&f=0.030&k=0.062&stopOnExtinction=false&seedMode=stripe"
    "size=50&maxIterations=1200&f=0.030&k=0.062&stopOnExtinction=false&seedMode=stripe"
    "size=64&maxIterations=2000&f=0.030&k=0.062&stopOnExtinction=false&seedMode=stripe"
    "size=80&maxIterations=3000&f=0.030&k=0.062&stopOnExtinction=false&seedMode=stripe"
    "size=96&maxIterations=4000&f=0.030&k=0.062&stopOnExtinction=false&seedMode=stripe"
    "size=120&maxIterations=6000&f=0.030&k=0.062&stopOnExtinction=false&seedMode=stripe"
    "size=150&maxIterations=8000&f=0.030&k=0.062&stopOnExtinction=false&seedMode=stripe"
    "size=180&maxIterations=10000&f=0.030&k=0.062&stopOnExtinction=false&seedMode=stripe"
    "size=200&maxIterations=12000&f=0.030&k=0.062&stopOnExtinction=false&seedMode=stripe"
)

for i in "${!grayscott_tests[@]}"; do
    params="${grayscott_tests[$i]}"
    echo "Pedido $((i+1))/10: grayscott?$params"
    curl -s "http://localhost:8000/grayscott?$params" -o outputs/grayscott_$((i+1)).png
    echo "  -> guardado outputs/grayscott_$((i+1)).png"
    sleep 2   # Gray-Scott pode demorar mais, pausa maior
done

# ===================================================
# DNA - 10 pedidos
# Parâmetros: seq1, seq2, minLength, stopOnFirst
# Usar sequências de comprimento crescente (bases repetidas)
# ===================================================
echo "--- DNA ---"

repeat() { for i in $(seq 1 $2); do echo -n "$1"; done; }

seq_lengths=(10 20 40 60 80 100 120 150 180 200)
minLengths=(3 5 8 10 12 15 18 20 25 30)

for i in "${!seq_lengths[@]}"; do
    len=${seq_lengths[$i]}
    minLen=${minLengths[$i]}
    # Gerar sequência de 'A' e 'T' alternados para simplicidade
    seq1=$(repeat "AT" $((len/2)))
    seq2=$(repeat "AT" $((len/2)))
    echo "Pedido $((i+1))/10: dna?seq1=$seq1&seq2=$seq2&minLength=$minLen&stopOnFirst=False"
    curl -s "http://localhost:8000/dna?seq1=$seq1&seq2=$seq2&minLength=$minLen&stopOnFirst=False" -o outputs/dna_$((i+1)).html
    echo "  -> guardado outputs/dna_$((i+1)).html"
    sleep 1
done

echo "=== Todos os pedidos concluídos ==="
echo "Verifique o ficheiro complexity/complexities.csv para as métricas."