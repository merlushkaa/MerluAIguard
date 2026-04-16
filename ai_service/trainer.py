import pandas as pd
import numpy as np
import torch
import torch.nn as nn
from torch.utils.data import DataLoader, TensorDataset
from model import AntiCheatLSTM, export_to_onnx
import os

def train_model(csv_path="../train_data.csv", model_dir="models", epochs=10, batch_size=32, lr=0.001):
    if not os.path.exists(csv_path):
        print(f"No training data found at {csv_path}")
        return

    df = pd.read_csv(csv_path, header=None)
    data = df.iloc[:, 1:7].values
    labels = df.iloc[:, 7].values
    nicks = df.iloc[:, 0].values

    sequences = []
    target_labels = []
    
    unique_nicks = np.unique(nicks)
    for nick in unique_nicks:
        nick_data = data[nicks == nick]
        nick_labels = labels[nicks == nick]
        
        for i in range(len(nick_data) - 40 + 1):
            sequences.append(nick_data[i:i+40])
            target_labels.append(nick_labels[i+39])

    if not sequences:
        print("Not enough data to create sequences of 40.")
        return

    X = torch.tensor(np.array(sequences), dtype=torch.float32)
    y = torch.tensor(np.array(target_labels), dtype=torch.float32).unsqueeze(1)

    dataset = TensorDataset(X, y)
    loader = DataLoader(dataset, batch_size=batch_size, shuffle=True)

    device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
    model = AntiCheatLSTM().to(device)
    criterion = nn.BCELoss()
    optimizer = torch.optim.Adam(model.parameters(), lr=lr)

    print(f"Training on {device} with {len(X)} sequences...")

    model.train()
    for epoch in range(epochs):
        epoch_loss = 0
        for batch_X, batch_y in loader:
            batch_X, batch_y = batch_X.to(device), batch_y.to(device)
            
            optimizer.zero_grad()
            outputs = model(batch_X)
            loss = criterion(outputs, batch_y)
            loss.backward()
            optimizer.step()
            
            epoch_loss += loss.item()
        
        print(f"Epoch [{epoch+1}/{epochs}], Loss: {epoch_loss/len(loader):.4f}")

    if not os.path.exists(model_dir):
        os.makedirs(model_dir)
    
    torch.save(model.state_dict(), os.path.join(model_dir, "model.pth"))
    export_to_onnx(model.cpu(), os.path.join(model_dir, "model.onnx"))
    print("Training complete and models saved.")

if __name__ == "__main__":
    train_model()
