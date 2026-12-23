#include <cuda_runtime.h>
#include <iostream>
#include <vector>
#include <chrono>
#include <cmath>
#include <cstdint>
#include <string>

#define CUDA_CHECK(call) do { \
    cudaError_t err = call; \
    if (err != cudaSuccess) { \
        std::cerr << "CUDA Error: " << cudaGetErrorString(err) \
                  << " at line " << __LINE__ << std::endl; \
        exit(EXIT_FAILURE); \
    } \
} while (0)

using Clock = std::chrono::high_resolution_clock;

double cpuMilliseconds(Clock::time_point start) {
    return std::chrono::duration<double, std::milli>(
        Clock::now() - start
    ).count();
}

// --------------------------------------------------
// EXPERIMENT 1: VECTOR ADDITION
// --------------------------------------------------

__global__ void vectorAddKernel(
    const float* A, const float* B, float* C, int n) {

    int i = blockIdx.x * blockDim.x + threadIdx.x;

    if (i < n) {
        C[i] = A[i] + B[i];
    }
}

void runVectorAddition() {

    const int N = 1 << 22;
    const size_t bytes = N * sizeof(float);

    std::vector<float> A(N), B(N), cpuC(N), gpuC(N);

    for (int i = 0; i < N; i++) {
        A[i] = static_cast<float>(i) * 0.5f;
        B[i] = static_cast<float>(i) * 0.25f;
    }

    auto cpuStart = Clock::now();

    for (int i = 0; i < N; i++) {
        cpuC[i] = A[i] + B[i];
    }

    double cpuTime = cpuMilliseconds(cpuStart);

    float *dA, *dB, *dC;

    CUDA_CHECK(cudaMalloc(&dA, bytes));
    CUDA_CHECK(cudaMalloc(&dB, bytes));
    CUDA_CHECK(cudaMalloc(&dC, bytes));

    CUDA_CHECK(cudaMemcpy(dA, A.data(), bytes, cudaMemcpyHostToDevice));
    CUDA_CHECK(cudaMemcpy(dB, B.data(), bytes, cudaMemcpyHostToDevice));

    int threads = 256;
    int blocks = (N + threads - 1) / threads;

    cudaEvent_t start, stop;
    CUDA_CHECK(cudaEventCreate(&start));
    CUDA_CHECK(cudaEventCreate(&stop));

    CUDA_CHECK(cudaEventRecord(start));

    vectorAddKernel<<<blocks, threads>>>(dA, dB, dC, N);

    CUDA_CHECK(cudaGetLastError());
    CUDA_CHECK(cudaEventRecord(stop));
    CUDA_CHECK(cudaEventSynchronize(stop));

    float gpuTime = 0;
    CUDA_CHECK(cudaEventElapsedTime(&gpuTime, start, stop));

    CUDA_CHECK(cudaMemcpy(gpuC.data(), dC, bytes, cudaMemcpyDeviceToHost));

    bool correct = true;

    for (int i = 0; i < N; i++) {
        if (std::fabs(cpuC[i] - gpuC[i]) > 0.0001f) {
            correct = false;
            break;
        }
    }

    std::cout << "\nVECTOR ADDITION\n";
    std::cout << "Elements: " << N << "\n";
    std::cout << "CPU time (ms): " << cpuTime << "\n";
    std::cout << "GPU kernel time (ms): " << gpuTime << "\n";
    std::cout << "Speedup (kernel-only): " << cpuTime / gpuTime << "\n";
    std::cout << "Correct: " << (correct ? "true" : "false") << "\n";

    CUDA_CHECK(cudaEventDestroy(start));
    CUDA_CHECK(cudaEventDestroy(stop));
    CUDA_CHECK(cudaFree(dA));
    CUDA_CHECK(cudaFree(dB));
    CUDA_CHECK(cudaFree(dC));
}

// --------------------------------------------------
// EXPERIMENT 2: MATRIX MULTIPLICATION
// --------------------------------------------------

__global__ void matrixMultiplyKernel(
    const float* A, const float* B, float* C, int N) {

    int col = blockIdx.x * blockDim.x + threadIdx.x;
    int row = blockIdx.y * blockDim.y + threadIdx.y;

    if (row < N && col < N) {
        float sum = 0.0f;

        for (int k = 0; k < N; k++) {
            sum += A[row * N + k] * B[k * N + col];
        }

        C[row * N + col] = sum;
    }
}

void runMatrixMultiplication() {

    const int N = 512;
    const size_t bytes = N * N * sizeof(float);

    std::vector<float> A(N * N), B(N * N);
    std::vector<float> cpuC(N * N), gpuC(N * N);

    for (int i = 0; i < N * N; i++) {
        A[i] = 1.0f;
        B[i] = 2.0f;
    }

    auto cpuStart = Clock::now();

    for (int row = 0; row < N; row++) {
        for (int col = 0; col < N; col++) {
            float sum = 0.0f;

            for (int k = 0; k < N; k++) {
                sum += A[row * N + k] * B[k * N + col];
            }

            cpuC[row * N + col] = sum;
        }
    }

    double cpuTime = cpuMilliseconds(cpuStart);

    float *dA, *dB, *dC;

    CUDA_CHECK(cudaMalloc(&dA, bytes));
    CUDA_CHECK(cudaMalloc(&dB, bytes));
    CUDA_CHECK(cudaMalloc(&dC, bytes));

    CUDA_CHECK(cudaMemcpy(dA, A.data(), bytes, cudaMemcpyHostToDevice));
    CUDA_CHECK(cudaMemcpy(dB, B.data(), bytes, cudaMemcpyHostToDevice));

    dim3 threads(16, 16);
    dim3 blocks(
        (N + threads.x - 1) / threads.x,
        (N + threads.y - 1) / threads.y
    );

    cudaEvent_t start, stop;
    CUDA_CHECK(cudaEventCreate(&start));
    CUDA_CHECK(cudaEventCreate(&stop));

    CUDA_CHECK(cudaEventRecord(start));

    matrixMultiplyKernel<<<blocks, threads>>>(dA, dB, dC, N);

    CUDA_CHECK(cudaGetLastError());
    CUDA_CHECK(cudaEventRecord(stop));
    CUDA_CHECK(cudaEventSynchronize(stop));

    float gpuTime = 0;
    CUDA_CHECK(cudaEventElapsedTime(&gpuTime, start, stop));

    CUDA_CHECK(cudaMemcpy(gpuC.data(), dC, bytes, cudaMemcpyDeviceToHost));

    bool correct = true;

    for (int i = 0; i < N * N; i++) {
        if (std::fabs(cpuC[i] - gpuC[i]) > 0.01f) {
            correct = false;
            break;
        }
    }

    std::cout << "\nMATRIX MULTIPLICATION\n";
    std::cout << "Matrix dimensions: " << N << " x " << N << "\n";
    std::cout << "CPU time (ms): " << cpuTime << "\n";
    std::cout << "GPU kernel time (ms): " << gpuTime << "\n";
    std::cout << "Speedup (kernel-only): " << cpuTime / gpuTime << "\n";
    std::cout << "Correct: " << (correct ? "true" : "false") << "\n";

    CUDA_CHECK(cudaEventDestroy(start));
    CUDA_CHECK(cudaEventDestroy(stop));
    CUDA_CHECK(cudaFree(dA));
    CUDA_CHECK(cudaFree(dB));
    CUDA_CHECK(cudaFree(dC));
}

// --------------------------------------------------
// EXPERIMENT 3: IMAGE PROCESSING
// --------------------------------------------------

__global__ void invertImageKernel(
    const unsigned char* input,
    unsigned char* output,
    int totalPixels) {

    int i = blockIdx.x * blockDim.x + threadIdx.x;

    if (i < totalPixels) {
        output[i] = 255 - input[i];
    }
}

void runImageProcessing() {

    const int width = 1920;
    const int height = 1080;
    const int totalPixels = width * height;
    const size_t bytes = totalPixels * sizeof(unsigned char);

    std::vector<unsigned char> input(totalPixels);
    std::vector<unsigned char> cpuOutput(totalPixels);
    std::vector<unsigned char> gpuOutput(totalPixels);

    for (int i = 0; i < totalPixels; i++) {
        input[i] = static_cast<unsigned char>(i % 256);
    }

    auto cpuStart = Clock::now();

    for (int i = 0; i < totalPixels; i++) {
        cpuOutput[i] = 255 - input[i];
    }

    double cpuTime = cpuMilliseconds(cpuStart);

    unsigned char *dInput, *dOutput;

    CUDA_CHECK(cudaMalloc(&dInput, bytes));
    CUDA_CHECK(cudaMalloc(&dOutput, bytes));

    CUDA_CHECK(cudaMemcpy(
        dInput, input.data(), bytes, cudaMemcpyHostToDevice
    ));

    int threads = 256;
    int blocks = (totalPixels + threads - 1) / threads;

    cudaEvent_t start, stop;
    CUDA_CHECK(cudaEventCreate(&start));
    CUDA_CHECK(cudaEventCreate(&stop));

    CUDA_CHECK(cudaEventRecord(start));

    invertImageKernel<<<blocks, threads>>>(
        dInput, dOutput, totalPixels
    );

    CUDA_CHECK(cudaGetLastError());
    CUDA_CHECK(cudaEventRecord(stop));
    CUDA_CHECK(cudaEventSynchronize(stop));

    float gpuTime = 0;
    CUDA_CHECK(cudaEventElapsedTime(&gpuTime, start, stop));

    CUDA_CHECK(cudaMemcpy(
        gpuOutput.data(), dOutput, bytes, cudaMemcpyDeviceToHost
    ));

    bool correct = (cpuOutput == gpuOutput);

    std::cout << "\nIMAGE PROCESSING\n";
    std::cout << "Image dimensions: " << width << " x " << height << "\n";
    std::cout << "Pixels processed: " << totalPixels << "\n";
    std::cout << "CPU time (ms): " << cpuTime << "\n";
    std::cout << "GPU kernel time (ms): " << gpuTime << "\n";
    std::cout << "Speedup (kernel-only): " << cpuTime / gpuTime << "\n";
    std::cout << "Correct: " << (correct ? "true" : "false") << "\n";

    CUDA_CHECK(cudaEventDestroy(start));
    CUDA_CHECK(cudaEventDestroy(stop));
    CUDA_CHECK(cudaFree(dInput));
    CUDA_CHECK(cudaFree(dOutput));
}

// --------------------------------------------------
// MAIN
// --------------------------------------------------

int main() {

    cudaDeviceProp properties;
    CUDA_CHECK(cudaGetDeviceProperties(&properties, 0));

    std::cout << "====================================\n";
    std::cout << " TASKSTORM CUDA COMPUTING ENGINE\n";
    std::cout << "====================================\n";

    std::cout << "GPU: " << properties.name << "\n";
    std::cout << "GPU memory (MB): "
              << properties.totalGlobalMem / (1024 * 1024) << "\n";
    std::cout << "CUDA compute capability: "
              << properties.major << "." << properties.minor << "\n";

    runVectorAddition();
    runMatrixMultiplication();
    runImageProcessing();

    CUDA_CHECK(cudaDeviceSynchronize());

    std::cout << "\n====================================\n";
    std::cout << " ALL CUDA EXPERIMENTS FINISHED\n";
    std::cout << "====================================\n";

    return 0;
}
