import torch
import torch.nn as nn

class AntiCheatLSTM(nn.Module):
    def __init__(self, input_size=6, hidden_size=128, num_layers=3, dropout=0.2):
        super(AntiCheatLSTM, self).__init__()
        self.hidden_size = hidden_size
        self.num_layers = num_layers
        
        self.lstm = nn.LSTM(input_size, hidden_size, num_layers, 
                            batch_first=True, dropout=dropout)
        
        self.fc = nn.Linear(hidden_size, 1)
        self.sigmoid = nn.Sigmoid()

    def forward(self, x):
        h0 = torch.zeros(self.num_layers, x.size(0), self.hidden_size).to(x.device)
        c0 = torch.zeros(self.num_layers, x.size(0), self.hidden_size).to(x.device)
        
        out, _ = self.lstm(x, (h0, c0))
        
        out = self.fc(out[:, -1, :])
        out = self.sigmoid(out)
        return out

def export_to_onnx(model, path="models/model.onnx"):
    model.eval()
    dummy_input = torch.randn(1, 40, 6)
    torch.onnx.export(model, dummy_input, path, 
                      input_names=['input'], output_names=['output'],
                      dynamic_axes={'input': {0: 'batch_size'}, 'output': {0: 'batch_size'}})
    print(f"Model exported to {path}")
